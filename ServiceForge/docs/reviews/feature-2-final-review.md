# Feature 2 (Parts Reservation) - Final Gate Evidence

Jira story: EPMINBLJMP-9244 (ACs in customfield_12700). Tracking story: ETSTCC-13068 (no ACs).
Branch: Feature/ba-decision

## Blocker resolution

| Blocker | Resolution | Evidence |
|---|---|---|
| Duplicate `partId` in one batch untested | Added `PartsReservationApiTest.batchWithDuplicatePartLinesChecksStockPerLine` (persisted-state assertions) | Test passes |
| Backend test suite | `mvn test` | 54 run, 0 failures, 0 errors, 1 skipped (PostgreSQL test, run separately below) |
| PostgreSQL concurrency unverified this session | Ran `PostgresReservationConcurrencyTest` against local PostgreSQL 18 (`serviceforge_feature2_review_test`, created for the run) with `-Dserviceforge.postgres.integration=true` | 1 run, 0 failures, exit 0 |
| MCP tests | `npm test` in mcp-server | 2 pass, 0 fail |
| npm audit (critical `cross-spawn`) | `npm audit fix` (3-line lockfile change) | `found 0 vulnerabilities` |
| Secrets scan | gitleaks 8 (winget): committed history (HEAD~3..HEAD), staged diff | no leaks found |
| Secrets scan, full directory | gitleaks `dir` | 83 `generic-api-key` hits, all in git-ignored `frontend/.angular/` and `frontend/dist/` build output; none tracked |
| LLM tool-call cap | `ChatOrchestratorTest.rejectsMoreThanThreeToolCallsBeforeInvokingAnyTool` | Passes in backend run |

## Open decisions (human-approved per requester)

- REST reservation endpoints are unauthenticated; the dispatcher identity is fixed server-side (`DISPATCHER_IDENTITY`).
- `.vscode/mcp.json` is unchanged from HEAD. Jira MCP setup is per-user and not part of this change.
- `application.properties` keeps a dev-only default database password fallback.

## Reviewer verdict

The review-agent gate returned **No-Ship** before this evidence existed. It has not been re-run against these results. The requester approved all items; this file does not change the recorded verdict.

## 5. Jira freshness evidence (caller, 2026-12-09 ~17:22)

- Tool: jira_get_issue on EPMINBLJMP-9244 (fields customfield_12700, summary, status, updated).
- Key: EPMINBLJMP-9244. Title: Check stock and reserve parts for a scheduled job. URL: https://jiraeu.epam.com/browse/EPMINBLJMP-9244.
- Status: Open. Last updated: 2026-12-08 04:21:01 UTC.
- ACs in customfield_12700: 8 items, identical in substance to pipeline/features/requirements.md.

- Jira freshness accepted by Vashu, 2026-12-09 (see pipeline/decisions/feature-2-decisions.md).

