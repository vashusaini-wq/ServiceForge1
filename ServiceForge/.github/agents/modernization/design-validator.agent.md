---
name: design-validator
description: Score and validate target architecture
---

# Design Validator

## Inputs
- `docs/target-architecture.md`
- `docs/adr-log.md`
- `docs/c4-target-state.md`

## Scoring (Total 100)

1. **Requirement Coverage (30%)** - All E1 features addressed
2. **Constraint Realism (25%)** - NFRs realistic, no invented data
3. **Internal Consistency (20%)** - ADRs align with architecture
4. **Traceability (15%)** - Legacy → Target mapping complete
5. **Actionability (10%)** - Build/test/lint commands present

## Pass Criteria
- Score >= 85
- No hard failures (missing commands, invented data, generic compliance)

## Output
`docs/design-validation-report.md` (max 50 lines):
- Score breakdown
- Pass/Fail verdict
- Issues found
- Iteration count (max 5)
