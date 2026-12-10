# E2 Modernization Agents

This folder contains agents for the **E2 Target Design Pipeline** that converts E1 (Reverse Engineering) findings into a buildable modernization backlog.

## Pipeline Flow

```
E1 Approved Package
        ↓
Step 1: Architecture & ADRs
        ↓ (Score >=85 + Human Approval)
Step 2: Planning & Routing
        ↓
Step 3: Stories, LLD & Test Design
        ↓
Build Pipeline
```

## Agents

### Step 1: Architecture Design
1. **target-architecture-designer.agent.md** - Generates target architecture, C4 diagrams, ADRs
2. **design-validator.agent.md** - Validates and scores architecture (must score >= 85)

### Step 2: Planning
3. **modernization-planner.agent.md** - Routes modules, creates sprint plan, risk register

### Step 3: Feature & Test Design
4. **feature-test-designer.agent.md** - Generates stories, LLDs, test scenarios

## Separation from Feature Pipeline Agents

**Feature Pipeline Agents** (`.github/agents/*.agent.md`):
- ba-agent.agent.md
- design-agent.agent.md
- developer-agent.agent.md
- qa-agent.agent.md
- review-agent.agent.md
- bugfix-agent.agent.md
- tester-agent.agent.md

**E2 Modernization Agents** (`.github/agents/modernization/*.agent.md`):
- target-architecture-designer.agent.md
- design-validator.agent.md
- modernization-planner.agent.md
- feature-test-designer.agent.md

## Usage

Invoke E2 agents only after E1 (Reverse Engineering) is complete and approved.
