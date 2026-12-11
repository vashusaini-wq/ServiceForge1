# Modernization Agents

**Purpose:** Specialized agents for the E2 Target Design Pipeline (stack migration)

---

## Agent Ecosystem

### Orchestrator

**modernization-orchestrator.agent.md**
- **Role:** Coordinates the complete E2 pipeline
- **Type:** Orchestrator (uses task tool to delegate)
- **When to use:** Starting or resuming modernization work
- **Delegates to:** All 3 specialized agents below
- **Validates:** Prerequisites, quality gates, folder structure

---

## Specialized Agents (Step 1-3)

### Step 1: Architecture & ADRs

**target-architecture-designer.agent.md**
- **Role:** Generate target architecture for stack migration
- **Type:** design-agent
- **Inputs:** 8 E1 artifacts, stack migration spec
- **Outputs:** target-architecture.md, adr-log.md, c4-target-state.md
- **Validation:** Must score >= 85/100

**design-validator.agent.md**
- **Role:** Validate architecture against stack migration requirements
- **Type:** code-review
- **Inputs:** Architecture documents
- **Outputs:** design-validation-report.md, gate-1-record.md
- **Scoring:** 5 dimensions (100 points total)

### Step 2: Planning & Routing

**modernization-planner.agent.md**
- **Role:** Generate modernization plan and module routing
- **Type:** general-purpose
- **Inputs:** Target architecture, code graph, feature catalog
- **Outputs:** routing table, plan, backlog, risks, token forecast
- **Validation:** 0% lift-and-shift, 20-24 weeks, 50+ tasks

### Step 3: Stories, LLD & Test Design

**feature-test-designer.agent.md**
- **Role:** Generate feature stories, LLDs, and test scenarios
- **Type:** general-purpose
- **Inputs:** Feature catalog, target architecture, routing table
- **Outputs:** stories, LLDs, test scenarios, test strategy
- **Validation:** Complete component mappings, equivalence coverage

---

## Agent Invocation

### Using the Orchestrator (Recommended)

```
"Run the complete E2 modernization pipeline"
→ Invokes modernization-orchestrator
  → Validates E1 prerequisites
  → Executes Step 1 (Architecture)
  → Validates architecture (score >= 85)
  → Executes Step 2 (Planning)
  → Validates planning (0% lift-and-shift)
  → Executes Step 3 (Stories/Tests)
  → Validates stories (complete mappings)
  → Generates summary documents
```

### Using Individual Agents (Advanced)

**Step 1 only:**
```
"Generate stack migration architecture"
→ Invokes target-architecture-designer
→ Then invoke design-validator manually
```

**Step 2 only:**
```
"Generate modernization plan"
→ Invokes modernization-planner
→ Requires Step 1 complete
```

**Step 3 only:**
```
"Generate feature stories and tests"
→ Invokes feature-test-designer
→ Requires Step 1 and 2 complete
```

---

## Quality Gates

### Gate 1: Architecture Approval (After Step 1)

**Automated Checks:**
- ✅ Validation score >= 85/100
- ✅ All 4 stack ADRs present
- ✅ All 8 E1 security findings addressed
- ✅ Component traceability complete

**Human Approval Required:**
- Review gate-1-record.md
- Approve or reject architecture
- Change status from PENDING → APPROVED

### Gate 2: Planning Validation (After Step 2)

**Automated Checks:**
- ✅ 0% lift-and-shift (enforced)
- ✅ Timeline 20-24 weeks
- ✅ Task count >= 50
- ✅ Risk level: HIGH

### Gate 3: Stories Validation (After Step 3)

**Automated Checks:**
- ✅ Angular → React mappings complete
- ✅ Spring Boot 3 → 4 mappings complete
- ✅ Equivalence harness covers all behavior
- ✅ E1 baseline tests referenced

---

## Comparison: Feature vs Modernization Pipeline

| Aspect | Feature Pipeline | Modernization Pipeline |
|--------|------------------|------------------------|
| **Location** | `.github/agents/*.agent.md` | `.github/agents/modernization/*.agent.md` |
| **Orchestrator** | Manual | modernization-orchestrator |
| **Stages** | Requirements → Design → Build → Test | Architecture → Planning → Stories/Tests |
| **Input** | Raw feature intent | E1 reverse engineering artifacts |
| **Output** | Working feature code | Modernization backlog |
| **Duration** | 1-2 weeks per feature | 20-24 weeks for migration |

---

**Created:** 2026-12-10  
**Status:** Active
