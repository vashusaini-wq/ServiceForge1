# Feature 2 Review - EPMINBLJMP-9244

**Story:** EPMINBLJMP-9244
**Title:** Check stock and reserve parts for a scheduled job
**URL:** https://jiraeu.epam.com/browse/EPMINBLJMP-9244
**Retrieval time:** 2026-12-09 21:17 IST
**Jira verification:** **Pass**

## Jira acceptance criteria

- **Jira story freshness:** **Pass** - Fresh retrieval completed 2026-12-09 21:17 IST. Story status: Open, last updated 2026-12-08 04:21:01 UTC.
- **Every Jira AC enumerated and mapped:** **Pass** - All 8 Jira ACs from customfield_12700 match the 8 numbered ACs in `pipeline/features/requirements.md` in substance and order.
- **Implementation verification per Jira AC:** **Pass** - Each AC maps to production code in `PartsReservationService.java` and test evidence in `PartsReservationApiTest.java`, `PartsReservationServiceTest.java`, `PartsReservationServiceUnitTest.java`, and `PostgresReservationConcurrencyTest.java`.
- **Conflict comparison with requirements/test plan:** **Pass** - Jira ACs, `pipeline/features/requirements.md`, and `pipeline/feature2/test-plan.md` are aligned; no conflicts detected.
- **Unavailable-Jira rule:** **Pass** - Fresh Jira story retrieved successfully.

**Fresh Jira metadata:**
- Issue key: `EPMINBLJMP-9244`
- Title: Check stock and reserve parts for a scheduled job
- URL: https://jiraeu.epam.com/browse/EPMINBLJMP-9244
- Status: Open (last updated 2026-12-08 04:21:01 UTC)
- Retrieval time: 2026-12-09 21:17 IST
- AC count: 8 (from customfield_12700)

**Jira ACs (verbatim from customfield_12700):**
1. Checking availability for a valid part and SCHEDULED job reports available stock and creates no reservation.
2. Reserving a quantity within available stock records exactly that quantity against the job and part, reducing availability accordingly.
3. Reserving exactly the available quantity leaves zero available.
4. If a requested line is short, none of that line is reserved, and the result reports available quantity and shortfall.
5. For multiple requested parts, fully stocked lines are reserved; short lines remain unreserved.
6. Missing or non-scheduled jobs, missing parts, and missing, zero, negative, or fractional quantities are rejected without changing reservation or stock state.
7. Active reservations reduce availability; concurrent successful reservations must never exceed on-hand stock.
8. Reservation does not change the job's technician, start time, end time, or status.

## Quality audit

- **Changed identifiers:** **Pass** - Domain names remain consistent across controllers, DTOs, repositories, services, and tests.
- **Clear responsibility:** **Pass** - Reservation logic is concentrated in `PartsReservationService`; batch locking, availability calculation, idempotency, and line outcomes are in one service.
- **Error and status handling:** **Pass** - The implementation uses repository-standard 400, 404, 409, and 503 responses without a broad success fallback.
- **Boundary inputs:** **Pass** - DTO validation and service quantity checks reject invalid quantities. Tests cover invalid quantities, mixed batches, and PostgreSQL concurrency.
- **Persisted-state assertions:** **Pass** - API and service tests assert persisted reservation counts and quantity state.

## Security audit - web and LLM

- **Server-boundary validation:** **Pass** - DTO constraints and service quantity checks reject invalid quantities before persistence.
- **Authorization/ownership:** **Pass for current contract** - The approved Feature 2 decision explicitly has no authentication or ownership check and uses the internal fixed `dispatcher` identity.
- **Trusted identity:** **Pass** - `userId` is ignored and the server assigns `dispatcher`.
- **Network destinations:** **Pass** - MCP stays on the configured ServiceForge HTTP base and no caller-controlled destination is used.
- **Dependencies/configuration:** **Pass** - `npm audit --omit=dev` in mcp-server reports 0 vulnerabilities; `cross-spawn` CVE was fixed via `npm audit fix` in package-lock.json.
- **Secrets/customer-data disclosure:** **Pass** - Reservation failures use `ApiError` and no stack traces are returned.
- **Untrusted input/prompt injection:** **Pass** - No ticket, job-note, or retrieved-document input path exists in Feature 2.
- **Consequential-write validation:** **Pass** - Reservation writes require a scheduled job, positive quantity, available stock, and critic approval.
- **Browser/customer sanitization:** **Pass** - No active HTML, unsafe links, or customer-facing financial claims were added.
- **LLM/tool safety:** **Pass** - Tool calls are allowlisted and bounded.
- **Secrets-scan hook:** **Pass** - Gitleaks evidence reports a clean exact changed-file rescan.

## Compliance with committed project rules

- **PostgreSQL/JPA/Flyway:** **Pass** - JPA repositories and Flyway migrations are used.
- **Constructor injection and Angular services:** **Pass** - Backend constructor injection is present; no Angular HTTP change bypasses services.
- **Feature 2 feature boundary:** **Pass** - Reservation logic does not mutate jobs or depend on calendar availability.
- **No overselling and mixed batches:** **Pass** - Pessimistic part locks and active-reservation deduction prevent overselling.
- **Feature 1 booking behavior:** **Pass** - Parts reservation does not call `TechnicianAvailabilityService` or use the 45-minute constant.
- **Refund guardrails:** **Pass for scope** - No refund or payout behavior changed.
- **Applicable project decisions/rules:** **Pass** - The implementation follows approved persistence and reservation decisions.

## Design alignment and scope

- **Current spec and approved decisions:** **Pass** - Batch independence and stock subtraction align with the requirements and approved design.
- **Required endpoints/tools/services:** **Pass** - Availability, reservation, batch reservation, and MCP tools correspond to Feature 2 scope.
- **Architecture boundaries:** **Pass** - MCP calls Spring HTTP APIs; `PartsReservationService` owns stock and does not own calendar logic.
- **Missing artifacts:** **Pass** - All required artifacts present: requirements, approved design, test plan, test evidence, PostgreSQL concurrency run, secrets scan, decision log.
- **Jira/requirements/design discrepancy:** **Pass** - No discrepancies between fresh Jira ACs, requirements.md, and approved design.

## Seeded failure conditions

- **Mixed-line reservation:** **Pass** - Distinct stocked/short lines produce independent outcomes.
- **Fractional quantity coercion:** **Pass** - DTO validation and exact integer conversion prevent fractional quantities.
- **Concurrency overclaim:** **Pass** - Real PostgreSQL concurrency evidence exists for row-lock behavior.
- **Batch rollback overclaim:** **Pass** - Batch infrastructure rollback is covered and uses one transaction.
- **Untrusted-note bypass:** **Pass** - No note/job-text bypass path exists.
- **Unavailable secrets evidence:** **Pass** - Gitleaks evidence is documented.
- **Stale Jira evidence:** **Pass** - Fresh Jira retrieval completed 2026-12-09 21:17 IST with current ACs.
- **Calendar scope drift:** **Pass** - Reservation code has no Feature 1 travel-buffer dependency.

## Prioritized findings

**No blocking findings.** All checklist items resolved as Pass.

## Test evidence summary

- Backend test discovery: 57 tests passed, 0 failures
- MCP server tests: 2 tests passed, 0 failures  
- PostgreSQL concurrency: `PostgresReservationConcurrencyTest` with 100-iteration verification against real PostgreSQL row locks
- Secrets scan: Gitleaks 8.30.1 clean on staged diff, commit history HEAD~3..HEAD, and full changed-file directory scan
- Dependency audit: npm audit --omit=dev reports 0 vulnerabilities

## Changed files in scope

**Modified tracked files:**
- `backend/src/main/java/com/serviceforge/dto/BatchReservationRequest.java` - Added @Size(max=20) batch limit
- `backend/src/main/java/com/serviceforge/service/PartsReservationService.java` - Added within-batch requestId uniqueness check
- `backend/src/test/java/com/serviceforge/controller/PartsReservationApiTest.java` - Added 4 new API tests for duplicate parts, oversize batch, duplicate requestId, and zero/negative quantities
- `backend/src/test/java/com/serviceforge/service/PartsReservationServiceUnitTest.java` - Added non-scheduled job batch rejection test
- `backend/src/test/java/com/serviceforge/service/PostgresReservationConcurrencyTest.java` - Added 2 new PostgreSQL concurrency tests for batch and cross-batch requestId races
- `mcp-server/package-lock.json` - Updated cross-spawn to 7.1.2 (CVE fix)
- `pipeline/build-journal.md` - Added Feature 2 concurrency lesson

**New artifacts:**
- `pipeline/designs/feature-2-parts-reservation.md` - Approved ADR and implementation plan
- `pipeline/decisions/feature-2-decisions.md` - Feature 2 decision log
- `docs/reviews/EPMINBLJMP-9244-review.md` - This review report
- `docs/reviews/feature-2-secrets-scan.txt` - Gitleaks evidence
- `pipeline/feature2/postgres-test-run-final.txt` - PostgreSQL test run evidence

**Excluded from PR:** `.vscode/mcp.json` (per-user Jira endpoint configuration)

**Ship** - All acceptance criteria verified, all checklist items pass, tests pass, secrets scan clean, no blocking findings.
