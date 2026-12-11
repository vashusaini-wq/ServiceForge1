---
name: feature-test-designer
description: Generate stories, LLDs, and test scenarios
---

# Feature Test Designer

## Inputs
- `plan/modernization-plan.md`
- `plan/task-backlog.md`
- `docs/reverse-engineering/16-acceptance-criteria.md`

## Outputs

### 1. `stories/feature-stories.md` (max 150 lines)
Per story:
- Story ID (reuse E1 AC IDs)
- As a... I want... So that...
- Acceptance Criteria (from E1)
- Module mapping

### 2. `lld-specs/<module>.md` (max 50 lines each)
Per module:
- Responsibilities
- APIs
- Data ownership
- Integrations
- Internal design

### 3. `behavioral-test-scenarios/<capability>.feature` (max 30 lines each)
Gherkin format:
- Given
- When
- Then

### 4. `tests/target-test-strategy.md` (max 80 lines)
- Functional tests
- NFR tests
- Compliance tests
- Equivalence harness (Target → Legacy parity)

## Rules
- Reuse E1 AC IDs unchanged
- One file per capability
- Reference E1 baselines, don't rewrite
