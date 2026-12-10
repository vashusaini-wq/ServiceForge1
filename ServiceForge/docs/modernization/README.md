# ServiceForge Modernization (E2 Pipeline)

This folder contains all outputs from the **E2 Target Design Pipeline** that converts E1 (Reverse Engineering) findings into a buildable modernization backlog.

## Folder Structure

```
docs/modernization/
├── architecture/          # Step 1: Architecture & ADRs
│   ├── target-architecture.md
│   ├── adr-log.md
│   ├── c4-target-state.md
│   ├── design-validation-report.md
│   └── gate-1-record.md
│
├── plan/                  # Step 2: Planning & Routing
│   ├── complexity-routing-table.md
│   ├── modernization-plan.md
│   ├── task-backlog.md
│   ├── risk-register.md
│   └── token-spend-forecast.md
│
├── stories/               # Step 3: Feature Stories
│   └── feature-stories.md
│
├── lld-specs/            # Step 3: Low-Level Design
│   ├── <module-a>.md
│   └── <module-b>.md
│
└── test-scenarios/       # Step 3: Test Scenarios
    ├── <capability-a>.feature
    └── <capability-b>.feature
```

## Pipeline Status

- ✅ **Step 1:** Architecture & ADRs (Score: 92/100 - PASS)
- ⏳ **Step 2:** Planning & Routing (In Progress)
- ⏳ **Step 3:** Stories, LLD & Test Design (Pending)

## E1 Inputs (Reverse Engineering)

Located in `docs/reverse-engineering/`:
- EXECUTIVE-SUMMARY.md
- 15-feature-catalog.md
- 18-nfr-baseline.md
- 19-compliance-map.md
- 5-code-graph.md
- 13-dead-code-exclusion-list.md

## Agents

E2 agents are located in `.github/agents/modernization/`:
1. target-architecture-designer.agent.md
2. design-validator.agent.md
3. modernization-planner.agent.md
4. feature-test-designer.agent.md
