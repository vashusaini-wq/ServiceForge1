---
name: target-architecture-designer
description: Generate target architecture from E1 findings
---

# Target Architecture Designer

## Inputs (Read First)
- `docs/reverse-engineering/EXECUTIVE-SUMMARY.md`
- `docs/reverse-engineering/15-feature-catalog.md`
- `docs/reverse-engineering/18-nfr-baseline.md`
- `docs/reverse-engineering/19-compliance-map.md`
- `docs/reverse-engineering/5-code-graph.md`

## Outputs

### 1. `docs/target-architecture.md`
Sections (max 50 lines each):
1. Executive Overview
2. Scope & Constraints (Graph Tier, Tech Stack)
3. Architecture Principles (Layering, Security, Versioning)
4. Target Containers (Service, Data, Stack, Build/Test/Lint commands)
5. Cross-Cutting Concerns (Auth, Logging, Security fixes)
6. NFR Budgets (use NEEDS-EVIDENCE if unknown)
7. Compliance & Data (specific, not generic)
8. ADR References
9. Traceability Matrix (Legacy → Target)

### 2. `docs/adr-log.md`
Format per ADR (max 20 lines):
- Context, Decision, Consequences
- 2+ Rejected Alternatives
- Traceability to E1

### 3. `docs/c4-target-state.md`
- Level 1: System Context
- Level 2: Container Diagram
- Level 3: Component Diagram
- Traceability table per level

## Rules
- No invented data (use NEEDS-EVIDENCE)
- Every service needs build/test/lint commands
- Address all E1 security findings
- Max 150 lines per file
