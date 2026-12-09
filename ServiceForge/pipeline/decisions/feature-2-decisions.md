# Feature 2 (Parts Reservation) - Decisions

## Authorization on REST reservation endpoints

- **Decision (approver-accepted by Vashu, 2026-12-09):** `/api/jobs/{id}/reservations*` and the chat confirm endpoint have no authentication or ownership check.
- **Reservation identity:** server-assigned `dispatcher`; client `userId` is ignored.
- **Network boundary:** the backend runs on the internal network for dispatchers. It must not be exposed publicly without adding authentication first.
- **Revisit when:** any customer-facing or externally reachable client is added.

## Batch size

- Batch reservation requests are capped at 20 lines (`BatchReservationRequest`), matching the chat turn limit. Oversize requests return 400 before any write.

## Database password fallback (dev only)

- `backend/src/main/resources/application.properties` uses `${DATABASE_PASSWORD:postgres}`. Accepted by Vashu on 2026-12-09 as a local-development default only.
- It must not be used in any shared, staging, or production environment. Set `DATABASE_PASSWORD` there.

## Requests within one batch

- A batch must not contain two lines with the same `requestId`. Such a batch is rejected with 400 before any write.
- Idempotency across separate batches (same `requestId` in a later request) is unchanged: identical payload returns the original reservation; mismatch returns 409.

## Dev database test-run risk (accepted)

- On 2026-12-09 a full-suite run against the local dev `postgres` database called `deleteAll()` on jobs and reservations (see `pipeline/feature2/test-plan.md` line 112). No snapshot was taken.
- Accepted by Vashu on 2026-12-09 as a residual risk.
- Open follow-up: `PartsReservationApiTest`, `PartsReservationServiceTest`, `TechnicianAvailabilityServiceTest`, and `ChatOrchestratorTest` do not yet check the database name before `deleteAll()`. Only `PostgresReservationConcurrencyTest` does.

## Jira freshness

- Accepted by Vashu on 2026-12-09: the 17:22 `jira_get_issue` fetch of EPMINBLJMP-9244 is the freshness record for this gate.

## Cross-batch requestId race and retry branch

- **Test added (2026-12-09):** `PostgresReservationConcurrencyTest.crossBatchRaceOnSameRequestIdDifferentPartsRetriesAndDetectsConflict` exercises the retry branch in `PartsReservationService.reserveBatch` (lines ~139-146).
- **Behavior:** When two batches race on the same `requestId` with different `partId`s (different row locks), the first wins and commits. The second's transaction fails with `DataIntegrityViolationException`, retries in a new transaction, and then hits the idempotency check which throws `IllegalStateException` ("requestId is already associated with a different reservation").
- **Test verification:** 100 iterations, each with two concurrent batches using the same `requestId` on different parts. Asserts exactly one RESERVED outcome and one CONFLICT outcome per iteration, with exactly one active reservation persisted.
- **HTTP layer:** The controller catches `IllegalStateException` and returns 409 Conflict (see `PartsReservationController` exception handler).

## Pipeline gate record

- **Approved by Vashu on 2026-12-09:** the Feature 2 ADR and implementation plan at `pipeline/designs/feature-2-parts-reservation.md`.
- **QA checkpoint approved on 2026-12-09:** VS Code test discovery passed 57 backend tests; MCP server tests passed 2 tests.
- **Review checkpoint:** the independent review report is persisted at `docs/reviews/EPMINBLJMP-9244-review.md`. It returned No-Ship with Jira freshness and exact diff-provenance marked Needs Human Decision because fresh Jira retrieval was unavailable. The human approved the recorded QA/review results and continued memory write on 2026-12-09.
