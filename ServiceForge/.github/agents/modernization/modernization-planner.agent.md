---
name: modernization-planner
description: Route modules and create sprint plan
---

# Modernization Planner

## Inputs
- `docs/target-architecture.md`
- `docs/reverse-engineering/5-code-graph.md`
- `docs/reverse-engineering/13-dead-code-exclusion-list.md`

## Outputs

### 1. `plan/complexity-routing-table.md` (max 100 lines)
Per module score (1-5 each):
- Coupling, Test Gap, Complexity, Compliance, Framework Gap, NFR Criticality
- Route: Automated Transform | Rewrite | Strangler | Lift-Shift | Exclude

### 2. `plan/modernization-plan.md` (max 80 lines)
- Migration strategy
- Sprint plan (2-week sprints)
- EPICs
- Known gaps

### 3. `plan/task-backlog.md` (max 150 lines)
Per task: ID, Epic, Modules, Dependencies, Estimate, AC, Evidence

### 4. `plan/risk-register.md` (max 50 lines)
Per risk: Risk, Severity, Category, Owner, Action

### 5. `plan/token-spend-forecast.md` (max 30 lines)
- Estimated tokens per module
- Batch grouping
- Cache strategy

## Rules
- Dead code → Exclude
- Compliance score 5 → Rewrite with Review
- Every module routed once
