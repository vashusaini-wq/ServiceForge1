# Feature 2 — Implementation Plan

**Status:** Approved by the user on 2026-12-08.
**Source baseline:** human-reviewed `pipeline/features/requirements.md`, current PostgreSQL/JPA implementation, and `docs/reviews/feature-2-review.md`
**Plan boundary:** this plan does not include release/expiry, UI work, Feature 1 changes, Jira retrieval, or secrets scanning. It includes the chat/MCP consumers listed in the reviewed requirements only where needed to use Feature 2 reservation APIs, plus directly required gap remediation.

## Existing implementation to preserve

| Area | Existing behavior |
|---|---|
| Persistence | PostgreSQL/JPA with Flyway; no mock store |
| Single-line reservation | `POST /api/jobs/{jobId}/reservations` |
| Stock invariant | availability = on-hand - active reservations |
| Concurrency primitive | pessimistic part-row lock |
| Job eligibility | `SCHEDULED` only |
| Duplicate primitive | unique `requestId` and same-payload lookup |
| Calendar boundary | no call to/travel-buffer change of Feature 1 |

The approved remediation must not reimplement or alter Feature 1's 45-minute half-open reservation intervals.

## Work breakdown

| Task ID | Task | Owner | Depends on | Output | Estimate | Observable done check |
|---|---|---|---|---|---:|---|
| T-01 | Add job-context availability contract | Backend developer | Approved design | `GET /api/jobs/{jobId}/parts/{partId}/availability`; read-only `SCHEDULED` job validation | 45 min | Unknown/non-`SCHEDULED` job is rejected; valid check returns on-hand/available and writes no reservation |
| T-02 | Introduce multi-line request/result DTOs | Backend developer | T-01 | DTOs for `(partId, quantity, requestId)` and per-line outcome | 60 min | Request/result model represents full and short line outcomes with per-line idempotency keys and no cross-line stock mutation |
| T-03 | Implement independent-line batch orchestration | Backend developer | T-01, T-02 | `POST /api/jobs/{jobId}/reservations/batch` in `PartsReservationService` | 90 min | Mixed batch returns HTTP 200 with a per-line outcome; full lines reserve exactly and short lines reserve none |
| T-04 | Lock batch parts deterministically | Backend developer | T-03 | Sorted deterministic `findByIdForUpdate` sequence and recheck | 60 min | Batch last-unit/concurrent writes never oversell; architecture test proves lock/recheck path exists |
| T-05 | Preserve single-line behavior and row-level no-overselling | Backend developer | T-04 | Existing single-line reserve remains compatible | 45 min | AC-2/AC-3/AC-4 pass; exact stock leaves zero; short line saves none |
| T-06 | Make validation errors use repository `ApiError` contract | Backend developer | Approved contract | Global/controller validation handling | 45 min | Missing/zero/negative/fractional/out-of-range quantities return HTTP 400 `ApiError` and cause no mutation |
| T-07 | Verify missing/invalid job and part handling | Backend developer | T-01, T-06 | Explicit request-level error handling | 45 min | Missing/non-`SCHEDULED` job and missing part return HTTP 404 `ApiError` and create no reservation |
| T-08 | Add PostgreSQL-backed concurrency tests | Tester / Backend developer | T-04, local PostgreSQL profile | Integration suite with real PostgreSQL transactions | 120 min | Two contenders for one unit produce exactly one winner and one active unit; repeated run is stable |
| T-09 | Add mixed-line acceptance coverage | Tester | T-03, T-06 | API/service tests for AC-5 and independent outcomes | 90 min | Stocked and short lines in one request produce independent persisted and response outcomes |
| T-10 | Add job-preservation and 45-minute isolation checks | Tester | T-01, T-05 | Job snapshot/architecture tests | 60 min | Job technician/time/status are unchanged; reservation code does not depend on calendar/travel-buffer service |
| T-11 | Add no-overselling and duplicate retry regressions | Tester | T-04, T-05 | Active reservation, exact-stock, retry, and mismatch tests | 90 min | Active sums never exceed on-hand; same existing retry behavior creates no second reservation |
| T-12 | Bound chat tool execution | Backend developer / Tester | Approved chat scope | Permit at most three tool calls per model response | 45 min | Three tool calls are accepted; four return uncertain without invoking MCP |
| T-13 | Bound chat completion output | Backend developer / Tester | Approved chat scope | Set the OpenAI-compatible completion request limit to 1,024 output tokens | 30 min | HTTP request asserts the output-token bound |
| T-14 | Block prompt disclosure | Backend developer / Tester | Approved chat scope | Refuse direct prompt requests before model invocation and use a fixed server-generated clarification instead of model text | 45 min | Prompt-extraction request skips model/MCP; free-form model text is never returned |
| T-15 | Prepare review evidence and unresolved-evidence report | Reviewer/Test lead | T-06 through T-14 | Test/AC evidence matrix; no Jira/secrets pass invented | 45 min | Evidence identifies pass/fail/blocked only; Jira remains unresolved if unavailable |

## Ordered dependencies

1. Implement T-01 → T-02 → T-03.
2. T-03 → T-04 → T-05.
3. T-06 and T-07 may proceed after T-01/T-02/T-03 where relevant.
4. T-08/T-09/T-10/T-11/T-12/T-13/T-14 require implementation tasks.
5. T-15 follows real test execution.

## Approved decisions

- The server assigns the fixed `dispatcher` identity; clients do not supply `userId`. This is for the trusted internal deployment and does not add authentication or public/tenant authorization.
- Availability uses `GET /api/jobs/{jobId}/parts/{partId}/availability`.
- Batch reservation uses `POST /api/jobs/{jobId}/reservations/batch`; mixed results return HTTP 200 with independent per-line outcomes.
- Invalid input returns HTTP 400 `ApiError`; missing job/part returns HTTP 404 `ApiError`; single-line shortage remains HTTP 409; infrastructure/persistence failure returns HTTP 503 `ApiError`.
- Each batch line has its own request ID. The same request ID and payload return the original reservation; a mismatched payload is rejected.
- One database transaction covers each batch. Infrastructure/persistence failure rolls back the whole batch; ordinary shortage outcomes remain independent.
- Feature 2 includes the chat/MCP consumer changes listed in its requirements artifacts, while preserving the existing server-side orchestration and confirmation flow.
- Chat completion requests are capped at 1,024 output tokens, and responses with more than three tool calls are rejected before execution.
- Direct requests for internal prompt text are refused before a model call, and free-form model text is never returned to the user.
- The user confirmed the application is deployed only behind a trusted internal access boundary and is not publicly exposed. This deployment constraint is required because the approved fixed dispatcher identity does not implement per-user authentication or tenant authorization.
- Reservation release/expiry remains out of scope.

### Review evidence

No implementation task can supply fresh Jira retrieval or secrets-scan evidence. T-12 must mark these Needs Human Decision/Blocked where evidence is absent.

## Build-ready checks limited to approved scope

The following checks are sufficiently derived from the requirements:

- availability creates no reservation;
- availability subtracts only active reservations;
- exact-stock and below-stock reservations store exact quantities;
- overstock lines store zero;
- mixed stock reserves full lines and leaves short lines unreserved;
- missing/non-`SCHEDULED` job and missing part create no mutation;
- zero/negative/fractional/absent quantities create no mutation;
- active reservations never exceed on-hand in PostgreSQL concurrency tests;
- duplicate submissions do not increase active quantity under the existing approved semantics;
- reservation does not mutate job fields or call the Feature 1 calendar service.

These are planned checks, not executed test claims.

## Estimates and critical path

- backend batch/locking work: approximately 300 minutes;
- validation/job handling: approximately 90 minutes;
- test design and PostgreSQL/mixed-line evidence: approximately 255 minutes;
- review evidence preparation: 45 minutes.

The critical path is `T-01/T-02 -> T-03/T-04 -> T-05 -> T-08/T-09/T-11/T-12/T-13/T-14 -> T-15`.

## Risks

- adding batch behavior without a clear HTTP contract will create an implementation/test mismatch;
- relying on H2 can conceal PostgreSQL locking issues;
- the fixed internal dispatcher identity does not provide authentication or public/tenant authorization;
- a future schema constraint or active reservation sum query can become inconsistent unless all writes use the same transaction/locking path;
- batch failure semantics must not be inferred from single-line rollback tests.

## Human approval gate

The user explicitly approved the ADR and this plan on 2026-12-08, including the API/status contract, fixed internal dispatcher identity, duplicate-request policy, batch failure semantics, Feature 2 chat/MCP consumer scope, and chat safety caps. On 2026-12-09, the user confirmed the deployment is internal-only and not publicly exposed. Build may proceed within this approved scope. QA/review approval remains a separate later gate.
