# Pipeline Modernization Folder

**Purpose:** Track modernization-specific pipeline artifacts separate from feature development

---

## Structure

```
pipeline/modernization/
├── decisions/          # Modernization decisions (like feature decisions)
├── rules/             # Modernization-specific rules and constraints
└── README.md          # This file
```

---

## Separation Rationale

**Feature Pipeline** (`pipeline/features/`, `pipeline/decisions/`)
- New feature development (Feature 1, Feature 2, etc.)
- Follows: Requirements → Design → Build → Test → Ship
- Incremental additions to existing system

**Modernization Pipeline** (`pipeline/modernization/`)
- Stack migration (Java 17→21, Spring Boot 3→4, Angular→React)
- Follows: E1 (Reverse Engineering) → E2 (Target Design) → E3 (Implementation)
- Wholesale transformation of existing system

---

## What Goes Here

### `decisions/`
- Stack migration decisions (why Java 21, why React, etc.)
- Architecture decisions specific to modernization
- Migration strategy decisions
- Reusable across modernization sprints

### `rules/`
- Modernization-specific constraints
- Stack migration guardrails
- Equivalence testing requirements
- Migration quality gates

---

## Related Folders

| Folder | Purpose |
|--------|---------|
| `docs/modernization/` | E2 outputs (architecture, plans, stories) |
| `.github/agents/modernization/` | E2 agents (architecture, planning, testing) |
| `pipeline/modernization/` | Modernization pipeline rules and decisions |
| `pipeline/features/` | Feature development specs |

---

**Created:** 2026-12-10  
**Context:** Stack migration project (Java 21 + Spring Boot 4 + React)
