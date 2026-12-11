# Feature 2 — Parts Reservation Architecture ADR

**Status:** Approved by the user on 2026-12-08.

## Context

Feature 2 lets a dispatcher check parts availability for an existing scheduled job and reserve exact requested quantities. The reviewed requirements use PostgreSQL/JPA/Flyway as the source of truth and require:

- availability may be checked only for an existing job with status `SCHEDULED`;
- availability is on-hand quantity minus active reservations;
- a line is reserved only when the whole requested positive whole-number quantity is available;
- mixed multi-line requests reserve fully available lines independently and leave short lines unreserved;
- no reservation or stock mutation for missing jobs, missing parts, invalid quantities, or non-`SCHEDULED` jobs;
- reservation operations must not mutate the existing job or reimplement Feature 1's 45-minute half-open calendar rule;
- duplicate submissions must never cause overselling; the user approved same-request/same-payload idempotency and rejection when a request ID is reused with a different payload.

This ADR supersedes stale mock-store, UI, release, and mock-release requirements in the repository's older architecture text. It does not supersede those stale sections as approved requirements; they are not retained in the baseline design.

## Existing implementation

The current implementation is PostgreSQL/JPA-backed:

- `JobRepository`, `PartRepository`, and `ReservationRepository` are JPA repositories.
- `reservations` persists `job_id`, `part_id`, quantity, caller-supplied `user_id`, `request_id`, timestamp, and status.
- `POST /api/jobs/{jobId}/reservations` performs a single-line reservation.
- `getAvailability`/`getAllAvailability` calculate on-hand minus active reservations.
- `PartRepository.findByIdForUpdate` provides a pessimistic PostgreSQL row lock.
- `reservation.requestId` has a unique database constraint.
- The service validates `SCHEDULED` status, positive quantity, part existence, stock, and critic approval.
- Flyway migrations create the PostgreSQL/JPA schema.
- Current availability endpoints do not include the job context.
- The current API accepts caller-supplied `userId`; no trusted session identity is used.
- The current code has no batch/multi-line API or independent-line orchestration.

This is existing evidence, not evidence that the unimplemented requirements gaps are complete.

## Decision

Use Spring services and JPA repositories as the application boundary, with PostgreSQL transactions as the concurrency authority.

### Components and responsibilities

1. **Job and part validation**
   - Resolve and validate an existing `SCHEDULED` job before availability or reservation.
   - Resolve each requested part.
   - Reject invalid quantities before stock mutation.
   - Do not call or modify Feature 1 scheduling/calendar services.

2. **Availability**
   - Bind availability lookup to an eligible job in the API and service contract.
   - Derive availability only as `on_hand_quantity - sum(ACTIVE reservations for the part)`.
   - Availability checks are read-only and create no reservations.
   - Existing scheduled jobs are not changed.

3. **Single-line and batch reservation**
   - Retain the existing protected single-line operation for compatibility.
   - Add a batch operation for multiple requested parts. It evaluates each line independently:
     - fully available line: reserve exactly the requested quantity;
     - short or unavailable line: reserve zero and report requested, available, and shortage quantities.
   - The batch operation has no cross-line rollback for a normally determined short line.
   - Missing jobs, non-`SCHEDULED` jobs, missing parts, and invalid quantities remain rejected for the affected request or line with no stock mutation.

4. **PostgreSQL concurrency**
   - Execute each batch reservation in one transaction.
   - Lock the affected part rows in deterministic part-ID order using `SELECT ... FOR UPDATE` before calculating availability.
   - Recheck availability after locking and before saving.
   - Preserve the database unique request-ID constraint and add second-check handling to cover concurrent submissions.
   - H2 tests may supplement development feedback but do not substitute for PostgreSQL row-lock/concurrency verification.

5. **Persistence and transaction boundary**
   - JPA/Flyway remains the only application persistence path.
   - Persist only new `ACTIVE` reservations after stock and critic checks pass.
   - The transaction commits successful independent lines and does not commit a short line.
   - Infrastructure or persistence failure rolls back the full batch.

6. **Identity and authorization**
   - This is a trusted internal app using the existing `dispatcher` identity.
   - The server assigns the fixed `dispatcher` identity; clients do not supply `userId`.
   - This decision does not add authentication or claim that a public/tenant authorization policy exists.

7. **Duplicate requests**
   - Each batch line carries its own request ID, matching the existing unique key per reservation.
   - Repeating a line request ID with the same payload returns the original reservation.
   - Reusing a line request ID with a different payload is rejected without another write.

### Chat/MCP consumer integration (approved addendum)

- Feature 2 includes the chat and MCP consumer changes listed in its requirements artifacts that are necessary to use the job-scoped availability and reservation APIs.
- The existing server-side orchestration, trusted internal dispatcher identity, and explicit reservation confirmation remain unchanged.
- Each model completion request asks for at most 1,024 output tokens. A response containing more than three tool calls is rejected before any tool executes.
- Direct requests for internal prompts are refused before a model call. Free-form model text is never returned; a no-tool response uses a fixed server-generated clarification.
- This scope clarification supersedes any implication in `pipeline/decisions/feature-3-decisions.md` that these Feature 2 API-consumer changes must wait for Feature 3; it does not expand Feature 2 into transcript persistence or unrelated chat behavior.

The user confirmed on 2026-12-09 that this application is deployed only behind a trusted internal access boundary and is not publicly exposed. The fixed dispatcher identity remains appropriate only under that deployment constraint.

## Data flow

### Availability check

`dispatcher -> job-context availability API -> load SCHEDULED job -> load part -> sum active reservations -> return on-hand and available quantities`

No write, critic call, or job mutation is required.

### Reservation

`dispatcher -> reservation API -> validate job/quantity/request -> begin transaction -> lock part row(s) -> recheck active availability -> invoke critic if stock is sufficient -> save one or more independent reservation rows -> commit`

Short lines return their computed result and do not call save or deduct stock.

## Approved API and response contract

- Availability: `GET /api/jobs/{jobId}/parts/{partId}/availability` validates that the job exists and is `SCHEDULED`, then reports on-hand and available quantities without writing a reservation.
- Batch reservation: `POST /api/jobs/{jobId}/reservations/batch` accepts multiple `(partId, quantity, requestId)` lines and returns one outcome per line. A mixed stocked/short response uses HTTP 200; stocked lines reserve exactly their requested amount and short lines reserve none while reporting available and shortage quantities.
- Single-line `POST /api/jobs/{jobId}/reservations` remains compatible. A single-line shortage remains HTTP 409.
- Invalid input returns HTTP 400 with `ApiError`; missing job or part returns HTTP 404 with `ApiError`; infrastructure/persistence failure returns HTTP 503 with `ApiError`.
- Validate request shape, job eligibility, and referenced parts before writing. A request-level validation/not-found error creates no reservations.

## Alternatives considered

- **Whole-request all-or-nothing:** rejected; the human-reviewed requirements explicitly make mixed lines independent.
- **Read stock without locking:** rejected; it permits two transactions to reserve the last unit.
- **Availability as on-hand only:** rejected; it promises stock already assigned by active reservations.
- **Database aggregate constraint as sole protection:** insufficient by itself; row locking plus an atomic recheck is required across JPA transactions.
- **UI-only protection:** rejected; UI behavior cannot prevent API or concurrent overselling.
- **Changing the Feature 1 travel-buffer value:** rejected; it is outside scope and would violate reservation/job isolation.
- **Using a global request lock:** rejected; serializing all parts adds avoidable contention and does not provide a stronger invariant than part-row locking.

## Risks and mitigations

| Risk | Technical mitigation |
|---|---|
| Two users reserve the last unit | Pessimistic PostgreSQL row lock, recheck, and active-reservation sum inside one transaction |
| Deadlock in batch requests | Lock batch parts in sorted part-ID order |
| Availability changes between check and reserve | Separate availability is read-only; reservation rechecks under the same lock |
| Mixed-line response hides a short line | Return explicit line outcome for each requested part |
| Caller controls identity | Assign the fixed internal `dispatcher` identity server-side and ignore client-supplied identity |
| H2 differs from PostgreSQL locking | Add and run a PostgreSQL-backed concurrency suite |
| Validation bypasses repository error shape | Add explicit/global `ApiError` handling and HTTP contract tests |
| Existing Feature 1 behavior changes | No dependency on calendar/technician availability and no job write |

## Assumptions

- starter on-hand quantities are test fixtures, not product policy;
- quantities are positive whole numbers;
- “active reservation” means `status = ACTIVE`;
- release/expiry behavior remains unspecified and is out of scope;
- the Feature 1 45-minute rule remains unchanged and is not revalidated by Feature 2.

## Open product decisions

The user approved the route, response, identity, duplicate-request, and persistence-failure choices above on 2026-12-08. Reservation release/expiry remains explicitly out of scope.

## Human approval gate

The user explicitly approved this ADR and its companion implementation plan on 2026-12-08 after selecting the API contract, fixed internal dispatcher identity, duplicate-request behavior, and batch failure semantics. Build may proceed within this approved scope.
