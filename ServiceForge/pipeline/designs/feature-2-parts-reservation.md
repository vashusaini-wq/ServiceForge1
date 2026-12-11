# Feature 2 — Check Stock and Reserve Parts for a Scheduled Job

## Architecture decision record

**Status:** Approved by the user on 2026-12-09
**Requirements:** [requirements.md](../features/requirements.md)
**Prior decisions:** [Feature 1 decision log](../decisions/feature-1-decisions.md), [PostgreSQL persistence decision](../decisions/postgresql-persistence.md)

### Context

Feature 2 adds availability reads and stock reservations for an existing job that is already in `SCHEDULED` status. It must not create or revalidate appointments and must not depend on technician-calendar booking rules. Stock and reservations are persistent backend state; MCP clients call Spring REST APIs over HTTP and do not access PostgreSQL directly.

The requirements allow independent mixed-batch outcomes: fully stocked lines are reserved, while short lines remain unreserved and are reported as shortages.

### Decision

- Keep availability and reservation business logic in `PartsReservationService`.
- Validate job status and request quantities in the service; validate HTTP DTO shape at the controller boundary.
- Define availability as on-hand quantity minus quantities in active reservations.
- Lock distinct requested parts in deterministic part-ID order before batch stock evaluation, preventing concurrent batch operations on the same stock rows from overselling.
- Implement each batch line as an independent outcome. Return `RESERVED` or `SHORT` per line and return HTTP `200` for a mixed batch.
- Return HTTP `409` for a single-line shortage, `400` for invalid input, `404` for missing job or part, and `503` for infrastructure failures.
- Use a stable caller-provided `requestId` as the idempotency key. Identical job/part/quantity retries return the original reservation; mismatched reuse returns `409`.
- Persist reservations through Spring Data JPA repositories and Flyway-managed PostgreSQL schema. Do not add a fallback mock stock store or direct MCP/database access.
- Preserve the existing fixed `dispatcher` identity on reservation records. Reservation operations must not mutate the job entity or the Feature 1 calendar.
- Use a row-lock-backed concurrency strategy and database uniqueness for reservation request IDs.
- Keep the MCP stock and reservation tools as thin HTTP clients of the Spring API.

### Alternatives and trade-offs

- **All-or-nothing batch:** rejected because the reviewed requirements require independent line outcomes.
- **Partial reservation for short lines:** rejected because only the full requested quantity may be reserved.
- **Availability without subtracting active reservations:** rejected because it permits the same stock to be promised twice.
- **Locking stock without a request-ID uniqueness key:** rejected because concurrent retries can create duplicate reservations.
- **Revalidating technician availability in Feature 2:** rejected because calendar behavior belongs exclusively to Feature 1.
- **Adding reservation release or expiry:** rejected as out of scope.

### Risks and mitigations

- Concurrent transactions can race on the same stock row or request ID. Mitigate with deterministic part row locks and database uniqueness; verify with the PostgreSQL concurrency suite.
- A batch can partially persist if one line fails internally. Short stock lines are ordinary successful outcomes, not failures; infrastructure/save failures must roll back the transaction.
- A caller can reuse a request ID with mismatched data. Compare job ID, part ID, and quantity and reject mismatch with `409`.
- Invalid quantity types or missing fields must not reach persistence. Use DTO validation plus exact integer conversion and positive whole-number checks.
- Infrastructure timeout or repository failure must not become a false zero-stock success. Return `503` with `ApiError` and avoid critic/save calls.
- The REST endpoints are internal-only and currently use a fixed server-side dispatcher identity; public exposure requires a separate authentication decision.

## Implementation plan

| ID | Task | Dependencies | Estimate | Done check |
|---:|---|---|---:|---|
| T1 | Finalize availability and reservation DTO/API contracts | Requirements accepted | 2–4 hours | Availability reads are non-mutating; single/batch contracts and error shapes are documented by executable tests. |
| T2 | Implement persistent JPA stock and reservation lookups with active-reservation deduction | T1 | 4–6 hours | Missing jobs/parts and invalid quantities produce no writes; availability reflects active reservations only. |
| T3 | Implement single reservations and stable request-ID idempotency | T2 | 4–6 hours | Same payload retries return the original reservation; mismatched reuse is rejected; stock remains unchanged on rejection. |
| T4 | Implement independent mixed-line batch transactions and row locking | T2, T3 | 6–8 hours | Fully stocked lines reserve fully, short lines reserve none, and infrastructure failure rolls back successful earlier lines. |
| T5 | Complete MCP HTTP tools for availability and reservation | T1–T4 | 3–5 hours | MCP tools expose only Spring API capabilities and preserve backend status/error semantics. |
| T6 | Verify acceptance criteria, concurrency, persistence, and calendar isolation | T2–T5 | 6–10 hours | H2 suite passes, PostgreSQL lock tests pass when enabled, MCP tests pass, and review gates are resolved. |

### Validation cases

- Availability does not mutate stock or reservations.
- Exact, below-stock, and above-stock quantities preserve the required reserved/short outcomes.
- Missing and non-scheduled jobs, missing parts, and invalid quantities return no writes.
- Mixed batches reserve stocked lines and leave short lines unreserved.
- Identical request-ID retries are idempotent; mismatched payload reuse conflicts.
- Two concurrent requests for the one remaining unit leave exactly one active reservation.
- Batch infrastructure failure rolls back earlier successful lines.
- Reservation operations preserve the existing job technician, start/end time, and status.
- Feature 2 source and tests do not depend on the Feature 1 travel-buffer constant.

### Approval

The user approved this ADR and implementation plan on 2026-12-09.
