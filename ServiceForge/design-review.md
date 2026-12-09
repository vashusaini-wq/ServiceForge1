# Feature 2 — Design Review

**Status:** Approved by the user on 2026-12-08.

## Baseline

This design addresses the human-reviewed requirements and the current PostgreSQL/JPA implementation. It also uses the 2026-12-07 Feature 2 review as gap evidence.

### Existing implementation that satisfies or partially satisfies requirements

- single-part availability derives on-hand minus `ACTIVE` reservations;
- a single-part reserve rechecks stock under `PartRepository.findByIdForUpdate`;
- reservations are persisted through JPA/Flyway;
- missing job, non-`SCHEDULED` job, missing part, invalid quantity, critic, and no-stock paths exist;
- the 39-test H2 suite was reported passing, but this is not PostgreSQL concurrency evidence;
- Feature 1 calendar behavior is not called or changed.

### Gaps that require remediation

1. **AC-5 mixed lines:** unsupported. The current service/controller handle one part only.
2. **Job-tied availability:** availability endpoints accept a part only and do not confirm `SCHEDULED` job eligibility.
3. **Caller identity:** `userId` comes from the request body and is not a trusted session identity.
4. **Validation body:** fractional/missing/invalid quantity status behavior is tested only partially; the common `ApiError` body contract is not verified.
5. **PostgreSQL concurrency:** the last-unit test ran on H2; real PostgreSQL locking is untested.
6. **Jira/secrets evidence:** a fresh Jira story retrieval and exact secrets scan remain unresolved outside this design stage.

## Challenge and resolved design improvements

- **Challenge: mixed lines could be implemented as whole-request rollback.**
  - Outcome: rejected. AC-5 requires successful stocked lines to reserve independently and short lines to remain unreserved.

- **Challenge: availability could be read once and reused for all batch lines.**
  - Outcome: rejected. Each reservation transaction must recheck with part-row locks immediately before save.

- **Challenge: active reservations may be summed in the application after an unlocked read.**
  - Outcome: rejected. PostgreSQL pessimistic locks make the final stock check and write indivisible.

- **Challenge: batch locking one part at a time could deadlock.**
  - Outcome: lock batch part rows in deterministic part-ID order.

- **Challenge: request identity can be trusted from `requestId`/`userId` payload fields.**
  - Outcome: the user approved a trusted-internal fixed `dispatcher` identity assigned server-side; clients must not control `userId`. This does not add authentication or authorize public/tenant use.

- **Challenge: duplicate `requestId` behavior can be invented beyond idempotency.**
  - Outcome: the user approved that the same request ID and payload return the original reservation, while a mismatched payload is rejected.

- **Challenge: short line can create a global 409 that blocks other lines.**
  - Outcome: rejected for batch behavior. The user approved HTTP 200 with independent line outcomes for mixed availability; a single-line shortage remains HTTP 409.

- **Challenge: validation can return framework default details instead of `ApiError`.**
  - Outcome: add a global or controller validation handler and verify response body/status. The precise status list remains tied to product review.

- **Challenge: H2 passing tests prove PostgreSQL concurrency.**
  - Outcome: rejected. PostgreSQL-backed concurrency is a separate required evidence item.

- **Challenge: a batch persistence failure can be described as committed partial success.**
  - Outcome: the user approved one database transaction per batch. Infrastructure/persistence failure rolls back the batch; normal short-stock outcomes remain independent.

## Alternatives and trade-offs

| Decision | Benefit | Trade-off / risk |
|---|---|---|
| Pessimistic part-row locks | Strong protection against concurrent overselling | Lock contention and retries may be needed under high concurrency |
| Deterministic batch lock order | Prevents batch deadlocks | Batch APIs must sort and validate unique part IDs consistently |
| Independent short-line outcomes | Matches AC-5 and avoids cross-line blocking | Batch HTTP contract is more complex and needs explicit status semantics |
| Keep existing idempotency implementation | Prevents known duplicate writes | The open payload-mismatch/identity policy could require later API changes |
| Assign fixed internal dispatcher identity server-side | Prevents request payloads from choosing the persisted identity | Does not provide authentication or public/tenant authorization |

## Failure and concurrency analysis

- Missing/non-`SCHEDULED` job: reject before part locking/writes.
- Missing part: reject affected line without saving.
- Invalid quantity: reject before stock mutation.
- Exactly equal stock: reserve full quantity and leave availability zero.
- Greater than stock: reserve zero and report available/shortage.
- Mixed stock: commit full lines and leave short lines unreserved.
- Last unit, concurrent users: one transaction locks and reserves; next transaction rechecks zero and rejects or reports shortage.
- Duplicate request: the same request ID/payload returns the original reservation; a mismatched payload is rejected.
- Persistence failure: the batch transaction rolls back on infrastructure/persistence failure; ordinary short lines remain independent outcomes.
- Job mutation: no job update is in the reservation path.
- Calendar boundary: no calendar service or 45-minute revalidation is in scope.

## Observable verification targets

Planned verification, not executed by this design stage:

| Target | Observable check |
|---|---|
| AC-1 | `SCHEDULED` job + valid part availability returns on-hand/available and creates no reservation |
| AC-2 | successful line stores exact job/part/quantity and decreases available quantity |
| AC-3 | exact-stock line leaves available quantity zero |
| AC-4 | overstock request stores zero for that line and reports available/shortage |
| AC-5 | a mixed batch reserves full lines and leaves short lines unreserved |
| AC-6 | missing/non-`SCHEDULED` job, missing part, and invalid quantity make no mutation |
| AC-7 | active reservations are deducted and PostgreSQL concurrent last-unit access permits one winner |
| AC-8 | technician, start, end, and status remain identical |
| Validation contract | invalid JSON quantities return a verified `ApiError` body and no mutation |
| Job tie | availability and reservation reject an unknown or non-`SCHEDULED` job |
| Identity | server assigns the fixed internal `dispatcher`; no authentication is added |
| Jira/secrets | cannot be claimed complete without fresh evidence |

## Unresolved decisions

No product decisions block the approved implementation scope. Reservation release/expiry remains out of scope. Fresh Jira acceptance criteria and exact-diff secrets-scan evidence remain required review evidence and are not supplied by these design decisions.

## Approval gate

The user explicitly approved the ADR and implementation plan on 2026-12-08, selecting the route/status contract, fixed internal dispatcher identity, duplicate-request behavior, and batch transaction failure policy. The final QA/review gate remains separate and has not been satisfied.
