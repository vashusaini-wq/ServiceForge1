# Feature 2 Review — Jira Identity Unresolved

**Review date:** 2026-12-08
**Jira key/title/URL:** **Needs Human Decision** — fresh Jira retrieval was explicitly prohibited by the caller.

## Jira acceptance criteria

- **Fetch the current Feature 2 Jira story:** **Needs Human Decision** — Jira was not queried or authenticated. No issue key, title, URL, or retrieval time is available.
- **Enumerate and map every AC:** **Needs Human Decision** — Fresh Jira ACs are unavailable. The accepted source remains `pipeline/features/requirements.md`; no Jira mapping can be asserted.
- **Verify ACs against implementation:** **Needs Human Decision** — Jira evidence is unavailable. Production verification is available for the accepted requirements, but Jira mapping remains unresolved.
- **Compare Jira ACs with requirements and test plan:** **Needs Human Decision** — No Jira AC set was retrieved, so conflicts cannot be determined.
- **Jira unavailable handling:** **Needs Human Decision** — Fresh Jira retrieval could not be performed as required by the caller's explicit instruction.

**Jira metadata:** Issue key, title, URL, and retrieval time: unavailable.

**Finding:** P1 — Jira cannot be compared with implementation or test evidence until an issue is freshly retrieved by an authorized reviewer.

## Quality audit

- **Changed identifiers describe domain behavior consistently:** **Pass** — `reserveBatch`, `BatchReservationLineRequest`, `ReservationLineResult`, and `DISPATCHER_IDENTITY` describe their domains consistently.
- **Changed methods have clear responsibility:** **Pass** — Reservation, batch orchestration, validation, availability, and persistence remain separated in `PartsReservationService.java` and `ReservationController.java`.
- **Error branches use documented shape/status:** **Pass** — 400/404/409/503 contracts are implemented in `ApiExceptionHandler.java:23-58`; batch success is HTTP 200.
- **Boundary and concurrent cases have explicit tests:** **Needs Human Decision** — H2 tests cover absent, zero, negative, fractional, maximum, duplicate, and competing cases, for example `PartsReservationApiTest.java:247-292` and `PartsReservationServiceTest.java:94-117`. PostgreSQL concurrency remains unverified.
- **Tests assert persisted state and external results:** **Pass** — API tests assert repository counts, availability, reservation IDs, HTTP statuses, and fixed identity in `PartsReservationApiTest.java:60-243`.

**Finding:** P1 — H2 competing-request evidence does not verify PostgreSQL behavior: `pipeline/feature2/test-plan.md:75-76,81-81`.

## Security audit — web and LLM

- **Server-boundary request validation:** **Pass** — `BatchReservationLineRequest.java:10-27` rejects absent and out-of-range quantities; the service revalidates quantity and referenced lines at `PartsReservationService.java:134-178`.
- **Ownership/tenant authorization:** **Pass** — The approved Feature 2 scope defines a trusted internal dispatcher with no tenant authorization policy. Supplied `userId` is ignored and the server assigns `dispatcher` in `PartsReservationService.java:26-36,91-93,198-206`.
- **Trusted identity/session context:** **Pass** — Identity is fixed server-side as `dispatcher`; HTTP tests confirm caller `userId` values do not become persisted identity at `PartsReservationApiTest.java:67-82,117-141`.
- **Outbound URL/SSR boundaries:** **Pass** — MCP accepts a configured ServiceForge base URL and sends bounded HTTP requests only to its API; no user-controlled destination is used (`mcp-server/src/index.ts:32-58`).
- **Dependencies/configuration:** **Needs Human Decision** — No exact-diff dependency or vulnerability audit evidence was supplied. The checklist cannot mark this clean or failed without an audit artifact.
- **Secrets/customer-data disclosure:** **Needs Human Decision** — No exact-diff secrets scan or log review evidence is available. No secret exposure was identified in the reviewed source, but absence of evidence cannot be a pass.
- **Untrusted notes treated as data:** **Needs Human Decision** — EC-10/X-S is blocked; no notes fields or notes guardrail exist in the accepted requirements or implementation. The test at `PartsReservationServiceUnitTest.java:223-227` confirms missing notes seams, not compliance with a nonexistent guardrail.
- **Consequential write validation/critic:** **Pass** — Stock and job validation occur before reservation, and the critic is invoked for fully stocked lines; MCP also requires human confirmation at `mcp-server/src/index.ts:260-273,292-334`.
- **Browser/customer output sanitization:** **Pass** — No HTML/customer-rendered output or generated financial claim was added. Responses use JSON DTOs and `ApiError`.
- **LLM/tool prompt-injection and resource bounds:** **Needs Human Decision** — MCP HTTP calls have a five-second timeout (`mcp-server/src/index.ts:49-58`) and tools are dispatcher-scoped, but EC-10/X-S notes behavior is blocked and cannot be verified as complete.
- **Secrets-scan hook clean:** **Needs Human Decision** — The checkout has no configured secrets-scan hook or exact-diff scan result. `pipeline/feature2/test-plan.md:93-93` also records this unavailable.

**Finding:** P1 — Exact-diff secrets scanning is unavailable and cannot be passed.
**Finding:** P1 — EC-10/X-S notes bypass remains blocked/out of scope in the accepted requirements, with no implementation guardrail to verify.

## Compliance with committed project rules

- **PostgreSQL/JPA/Flyway persistence:** **Pass** — JPA repositories and Flyway migrations are used. H2 tests are test infrastructure only, per `pipeline/decisions/postgresql-persistence.md:1-24`.
- **Constructor injection and Angular HTTP isolation:** **Pass** — `PartsReservationService` uses constructor injection. MCP remains an HTTP client of ServiceForge; no direct database access was found.
- **No Feature 1 job mutation or 45-minute reimplementation:** **Pass** — Reservation code does not change job fields or call availability/calendar services; test evidence is `PartsReservationServiceUnitTest.java:229-236`.
- **No stock oversell or independent mixed-line blocking:** **Pass** — Reservation availability subtracts ACTIVE reservations and batch lines independently reserve or report short; `PartsReservationService.java:150-216,218-266`.
- **Feature 1 overlap/calendar behavior unchanged:** **Pass** — `pipeline/rules/no-overlap-booking.md:1-14` remains isolated from reservation code. Feature 2 tests assert no calendar dependency.
- **Refund guardrails unchanged:** **Pass** — No support-ticket refund code or payout behavior was changed in the Feature 2 diff.
- **Applicable project rules checked:** **Pass** — The relevant PostgreSQL, availability, scope, and refund rules do not conflict with the reviewed paths.

**Finding:** P1 — PostgreSQL concurrency proof remains blocked. The implementation contains row locking and sorted locking (`PartsReservationService.java:180-186`; `PartRepository.java:13-16`), but actual PostgreSQL execution is unverified.

## Design alignment and scope

- **Diff follows approved Feature 2 design:** **Pass** — Job-context availability, independent batch lines, fixed dispatcher identity, request-ID handling, and transaction rollback follow `architecture-adr.md` and `implementation-plan.md`.
- **Endpoints/tools/services are required:** **Pass** — Availability, batch reservation, MCP stock/availability consumers, and fixed identity are part of the approved design.
- **MCP and Feature 1 responsibility separation:** **Pass** — MCP calls ServiceForge REST endpoints. Calendar availability remains in Feature 1 and the reservation service has no travel-buffer dependency.
- **Missing artifacts reported rather than implied:** **Pass** — Jira, PostgreSQL concurrency, secrets scan, and EC-10/X-S evidence are explicitly reported as blocked/unresolved.
- **Implemented behavior discrepancies recorded:** **Pass** — No discrepancy was found with the accepted `pipeline/features/requirements.md`, aside from the accepted Jira/secrets/concurrency evidence gaps.

**Finding:** P1 — PostgreSQL no-oversell cannot be shipped without real PostgreSQL concurrency evidence.
**Finding:** P2 — The test plan explicitly says EC-10/X-S is blocked and should not be treated as an approved requirement; it is not a Feature 2 acceptance gap.

## Seeded failure conditions (negative controls)

- **Mixed-line reservation:** **Pass** — Mixed-stock behavior reserves full lines and leaves short lines unreserved: `PartsReservationService.java:150-216`; `PartsReservationApiTest.java:117-164`.
- **Fractional quantity coercion:** **Pass** — `BigDecimal` validation and `intValueExact` reject fractional quantities: `BatchReservationLineRequest.java:10-27`; `PartsReservationService.java:142-155`; `PartsReservationApiTest.java:247-292`.
- **PostgreSQL concurrency overclaim:** **Pass** — The review does not treat H2 evidence as PostgreSQL proof; test-plan status is blocked.
- **Batch rollback overclaim:** **Pass** — Batch rollback is demonstrated by an injected infrastructure failure and repository rollback, not inferred from a single-line failure: `PartsReservationApiTest.java:213-243`; `PartsReservationServiceTest.java:157-170`.
- **Untrusted-note bypass:** **Needs Human Decision** — No notes contract exists. EC-10/X-S remains blocked and is not asserted to be implemented.
- **Unavailable secrets evidence:** **Needs Human Decision** — Secrets cleanliness is not asserted.
- **Stale Jira evidence:** **Needs Human Decision** — No Jira evidence or stale Jira content was presented as fresh.
- **Calendar scope drift:** **Pass** — Reservation code contains no Feature 1 travel-buffer or calendar dependency.

## Review result record

### Prioritized unresolved decisions/findings

1. **P1 — Jira acceptance criteria:** Fresh Jira retrieval is unavailable; issue key, title, URL, retrieval time, and AC mapping cannot be established.
2. **P1 — PostgreSQL concurrency:** Real PostgreSQL locking/concurrency is blocked; H2 tests are not target-database evidence.
3. **P1 — Secrets scan:** No exact-diff secrets-scan hook or result exists.
4. **P1 — EC-10/X-S:** Notes guardrail evidence is blocked; this is not an accepted Feature 2 requirement and should remain out of scope.

**No-Ship** — Fresh Jira ACs, PostgreSQL concurrency verification, exact-diff secrets evidence, and the explicitly blocked EC-10/X-S seam remain unresolved.
