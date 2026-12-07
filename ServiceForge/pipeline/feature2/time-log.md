# Feature 2 QA effort log

The Part A estimates in `test-plan.md` are per-case S/M/L estimates, not timed estimates for completing Part A. No start/stop timer was kept for the earlier Part A or implementation work, so those actual durations cannot be reconstructed reliably and are recorded as **not measured**, not guessed.

| Work item | Planned estimate | Actual measured time | Evidence / note |
|---|---:|---:|---|
| Part A — test plan | Per-case S/M/L in `test-plan.md` | Not measured | Completed earlier in this session; no elapsed-time record available |
| Part B — implementation and QA-agent/task setup | No aggregate estimate recorded | Not measured | Prior work predates timing; no reliable elapsed-time record |
| Part B — focused API and unit validation | — | Maven total 22.209 s | `PartsReservationApiTest,PartsReservationServiceUnitTest`; 16 tests passed before the final full-suite run |
| Part B — final full backend suite | — | Maven total 29.431 s | `test-run.txt`; 39 tests, 0 failures, 0 errors, 0 skipped, exit code 0 |

The final suite used the H2 test profile. PostgreSQL-specific concurrency validation remains a follow-up gap and is not included in the measured run.
