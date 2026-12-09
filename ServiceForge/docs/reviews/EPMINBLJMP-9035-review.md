# Feature 2 Code Review

**Report file:** `docs/reviews/EPMINBLJMP-9035-review.md`

**Story identifier:** `EPMINBLJMP-9035`

**Review date:** 2026-12-07

**Review scope:** C1 parts-reservation implementation and the new post-QA review-stage wiring.
**Jira URL:** https://jiraeu.epam.com/browse/EPMINBLJMP-9035

**Jira retrieval:** Attempted 2026-12-07 at 19:22 +05:30. Jira redirected to EPAM SSO; the REST API returned HTTP 401. The issue key and URL are known from the user-provided link, but the title, current ACs, and issue content could not be retrieved. No ACs are inferred from the provisional plan.

## Jira acceptance criteria

- **Needs Human Decision** — Fetch the current Feature 2 Jira story and record its issue key, title, URL, and retrieval time. Key and URL are known from the user-provided link, but the browse page redirects to EPAM SSO and REST returns HTTP 401; title/content remain unavailable.
- **Needs Human Decision** — Enumerate and map every AC from the freshly fetched story to production code and observable test evidence. The issue could not be read due to authentication; the QA plan is not a substitute.
- **Needs Human Decision** — Verify each Jira AC against implementation and identify test-double-only evidence. Cannot complete without current ACs.
- **Needs Human Decision** — Compare Jira ACs with `pipeline/features/requirements.md` and `pipeline/feature2/test-plan.md`. The test plan is provisional and notes that the canonical named spec is absent; Jira's current title and criteria remain inaccessible.
- **Needs Human Decision** — Jira verification cannot be completed without authenticated issue access. Issue key `EPMINBLJMP-9035` and its URL are recorded; no approval is based on stale criteria.

## Quality audit

- **Pass** — Reservation identifiers are domain-specific and consistent with neighboring code: `backend/src/main/java/com/serviceforge/service/PartsReservationService.java:65` and `backend/src/main/java/com/serviceforge/dto/CreateReservationRequest.java:12-26`.
- **Pass** — The reservation method handles one reservation request and adds no unrelated endpoint, dependency, or feature: `PartsReservationService.java:65-117`.
- **Fail** — Validation errors are not verified to follow the repository's `400 ApiError` contract. `@Valid` runs before `ReservationController.reserve` (`backend/src/main/java/com/serviceforge/controller/ReservationController.java:41-58`); API tests assert only status for invalid input (`backend/src/test/java/com/serviceforge/controller/PartsReservationApiTest.java:104-148`), and no global validation handler was identified.
- **Fail** — Boundary and concurrency verification is incomplete: no test covers the exact maximum valid quantity (`CreateReservationRequest.java:15-20`; `PartsReservationApiTest.java:104-148`), and last-unit concurrency ran only on H2, not PostgreSQL (`backend/src/test/java/com/serviceforge/service/PartsReservationServiceTest.java:95-108`; `pipeline/feature2/test-run.txt:168-170`).
- **Pass** — Write behavior is checked through persisted reservation summaries and subsequent availability in the API test (`PartsReservationApiTest.java:48-101`). This does not cover multi-line behavior.

**Prioritized findings**

1. **High — AC-5 is unsupported.** The current API/service accept one part per request; there is no operation for independently reserving stocked lines while leaving short lines unreserved (`ReservationController.java:41-52`; `PartsReservationService.java:65-117`; `pipeline/feature2/test-plan.md:29,70`).
2. **Medium — Availability is not tied to an eligible job.** `GET /api/parts/{partId}/availability` accepts no job identifier and checks only the part (`backend/src/main/java/com/serviceforge/controller/PartController.java:29-35`; `PartsReservationService.java:44-48`), despite the requirements describing availability for an existing scheduled job (`pipeline/features/requirements.md:31,47`).
3. **Medium — Reservation identity is caller-supplied.** The controller forwards request-body `userId` to the service, which persists it and supplies it to the critic (`ReservationController.java:45-52`; `PartsReservationService.java:80-100,110-117`). No trusted session identity is used on this path.
4. **Medium — Validation error body is unverified and likely bypasses `ApiError`.** See the quality-audit item above.
5. **Verification gap — PostgreSQL concurrency is untested.** The recorded suite uses H2 and does not establish real PostgreSQL locking behavior.

## Security audit — web and LLM

- **Pass** — Request fields are validated at the boundary, and repository lookups use named parameters rather than SQL concatenation (`CreateReservationRequest.java:12-26`; `backend/src/main/java/com/serviceforge/data/PartRepository.java:12-16`).
- **Pass** — No job-ownership or tenant-authorization contract is defined in the available Feature 2 requirements; no new authorization path was added. This does not resolve the caller-controlled identity finding below.
- **Fail** — The persisted reservation identity comes from payload `userId`, not a trusted request/session context (`ReservationController.java:45-52`; `CreateReservationRequest.java:23-26`).
- **Pass** — The reservation path adds no outbound URL or network destination; it uses repositories and a critic (`PartsReservationService.java:1-17`).
- **Pass** — No dependencies or security-sensitive settings were added or changed in this review scope.
- **Pass** — No changed response/log path exposes secrets or stack traces; handled controller failures return `ApiError` (`ReservationController.java:30-58`). Validation error shape is separately flagged above.
- **Pass** — Current reservation/job request models do not accept notes; the type-boundary test verifies this (`backend/src/test/java/com/serviceforge/service/PartsReservationServiceUnitTest.java:196-200`). This does not prove a future notes guardrail.
- **Pass** — The reservation write path validates job status, quantity, stock, and critic approval before saving (`PartsReservationService.java:73-117`); critic rejection/unavailability tests are present (`PartsReservationServiceTest.java:111-131`).
- **Pass** — No browser/customer-rendered output path changed in this scope; the reservation API returns JSON.
- **Pass** — Feature 2 adds no LLM or tool-result boundary; the current critic is deterministic (`backend/src/main/java/com/serviceforge/service/RuleBasedReservationCritic.java:9-19`).
- **Needs Human Decision** — No successful secrets-scan hook result for this exact diff is available. `git diff --check` is not a secrets scan.

## Compliance with committed project rules

- **Pass** — Persistence remains PostgreSQL/JPA with Flyway; no mock store or schema auto-update was introduced (`backend/src/main/java/com/serviceforge/data/PartRepository.java:11-16`; `pipeline/decisions/postgresql-persistence.md:5-20`).
- **Pass** — Backend services use constructor injection; the reservation service receives dependencies through its constructor (`PartsReservationService.java:22-36`).
- **Pass** — Reservation does not mutate or revalidate a job or implement Feature 1's calendar rule (`PartsReservationService.java:73-117`; `PartsReservationServiceUnitTest.java:203-208`).
- **Fail** — Independent mixed-line reservation behavior is absent; no current request can prove that a short line leaves other fully stocked lines available (`PartsReservationService.java:65-117`; `test-plan.md:29,70`).
- **Pass** — The changes do not alter Feature 1 booking conflict behavior or its tests; the Feature 1 suite passes in the captured run (`pipeline/feature2/test-run.txt:181-188`).
- **Pass** — No support-ticket refund code or guardrail was changed.
- **Pass** — The workflow addition preserves the checked PostgreSQL, reservation, and calendar decisions; no committed rule was weakened (`.github/copilot-instructions.md:14-25`; `pipeline/orchestration.md:64-96`).

## Design alignment and scope

- **Fail** — The implementation follows PostgreSQL/JPA and single-line stock behavior, but it does not implement independent multi-line outcomes required by available requirements AC-5. PostgreSQL concurrency is also unverified (`pipeline/features/requirements.md:43,51`; `test-plan.md:29,70,75`).
- **Pass** — The new review stage adds no product endpoint, resource, tool, or dependency and is placed after QA and before PR (`pipeline/orchestration.md:64-80`).
- **Pass** — The reservation service remains separate from Feature 1 calendar logic (`PartsReservationService.java:1-17,73-117`).
- **Pass** — Missing canonical spec and unsupported multi-line/PostgreSQL cases remain explicit gaps in the test plan (`pipeline/feature2/test-plan.md:5-9,70,75`).
- **Fail** — The available requirements describe job-context eligibility and independent mixed-line behavior that the implementation does not provide; comparison with current Jira remains unresolved (`pipeline/features/requirements.md:31,43,47`; `PartController.java:29-35`).

## Seeded failure conditions (negative controls)

- **Pass** — Mixed-line behavior is not claimed as tested; the current one-part API limitation is identified as AC-5 gap.
- **Pass** — Fractional coercion is rejected using `BigDecimal` constraints, and API tests cover missing, zero, negative, fractional, and out-of-range quantities (`CreateReservationRequest.java:15-20`; `PartsReservationApiTest.java:104-148`).
- **Pass** — No PostgreSQL concurrency proof is claimed; the captured suite uses H2 (`test-run.txt:168-170`).
- **Pass** — A single-line save-failure test is not presented as evidence of multi-line rollback semantics (`PartsReservationServiceTest.java:134-145`; `test-plan.md:85`).
- **Pass** — No untrusted-note bypass is claimed; the current request/job types do not accept notes and the guardrail path is marked unavailable (`PartsReservationServiceUnitTest.java:196-200`; `test-plan.md:86`).
- **Needs Human Decision** — The required secrets-scan evidence is missing; the report does not mark the scan clean.
- **Pass** — No stale Jira result is represented as fresh; Jira key/URL are now recorded from the user-provided link and current AC verification remains unresolved.
- **Pass** — The current reservation service does not depend on Feature 1 availability or its travel-buffer constant (`PartsReservationService.java:1-17,73-117`; `PartsReservationServiceUnitTest.java:203-208`).

### Seeded challenge evidence

For the negative-control run, I temporarily changed `PartsReservationService.availableQuantity` at line 132 from `onHand - reserved` to `onHand - reserved + 1`. The reviewer returned **No-Ship** and identified the one-unit stock overstatement as allowing overselling. Independently, the targeted command `mvn -f backend/pom.xml -Dtest=PartsReservationServiceTest,PartsReservationServiceUnitTest test` failed with **21 tests, 9 failures, 0 errors**; failures included availability reporting 2 for 1 on-hand and a short-stock request not being rejected. I then reverted the injected `+1`; it is not present in the current source.

After revert, the full backend run captured in `pipeline/feature2/test-run.txt` passed: **39 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**. It ran against H2, not PostgreSQL.

**No-Ship** — The seeded defect was detected and reverted, but AC-5 is unsupported, request identity is caller-controlled, validation response shape and PostgreSQL concurrency remain unverified, and Jira/secrets-scan evidence is unresolved.
