# Modernization Stack Migration Rules

**Applies to:** E2 Target Design Pipeline and E3 Implementation  
**Scope:** Java 21 + Spring Boot 4 + React migration

---

## Rule 1: Zero Lift-and-Shift

**Constraint:** No code can be lifted-and-shifted unchanged from current stack to target stack.

**Rationale:** 
- Java 17 → Java 21: Breaking changes in APIs, new features to adopt
- Spring Boot 3 → Spring Boot 4: Breaking changes in security, actuator, observability
- Angular → React: Complete paradigm shift (components, state, routing)

**Enforcement:**
- Complexity routing table MUST show 0% lift-and-shift
- Any module routed to "lift-and-shift" triggers validation failure

**Exceptions:** None

---

## Rule 2: Behavioral Equivalence Required

**Constraint:** Every target component must prove behavioral equivalence to legacy component.

**Rationale:**
- Users expect same functionality after migration
- Regression risk is high in full rewrites
- E1 regression baseline is the source of truth

**Enforcement:**
- Every target test must reference legacy baseline test
- Equivalence harness must cover all user-facing behavior
- No target component ships without equivalence proof

**Exceptions:** 
- Dead code (excluded, no equivalence needed)
- New observability features (additive, no legacy equivalent)

---

## Rule 3: Stack ADRs Mandatory

**Constraint:** Four stack migration ADRs must be present and approved before implementation.

**Required ADRs:**
1. ADR-STACK-001: Java 21 Migration
2. ADR-STACK-002: Spring Boot 4 Migration
3. ADR-STACK-003: Angular → React Migration
4. ADR-STACK-004: Build Tool Strategy

**Rationale:**
- Stack changes are architectural decisions
- Alternatives must be documented
- Consequences must be understood

**Enforcement:**
- Gate 1 approval requires all 4 ADRs present
- Missing ADR = validation failure

---

## Rule 4: Timeline Realism

**Constraint:** Modernization plan must be 20-24 weeks minimum.

**Rationale:**
- Complete frontend rewrite: 8-10 weeks
- Backend migration + breaking changes: 6-8 weeks
- Integration + testing: 4-6 weeks
- Buffer for unknowns: 2 weeks

**Enforcement:**
- Any plan <20 weeks triggers validation failure
- Planner agent must justify timeline with task breakdown

**Exceptions:**
- Reduced scope (e.g., backend-only migration)
- Must be explicitly documented in modernization-plan.md

---

## Rule 5: React Patterns Enforced

**Constraint:** All React components must follow modern patterns.

**Required:**
- Functional components (no class components)
- Hooks for state management (useState, useEffect, useContext)
- TypeScript (no plain JavaScript)
- React Router for routing
- Vite for build tooling

**Rationale:**
- Class components are legacy React
- Hooks are the modern standard
- TypeScript provides type safety

**Enforcement:**
- LLD specs must specify React patterns
- Code review checklist includes pattern validation

---

## Rule 6: Spring Boot 4 Breaking Changes Addressed

**Constraint:** All Spring Boot 3 → 4 breaking changes must be documented and addressed.

**Known Breaking Changes:**
- Security configuration (SecurityFilterChain changes)
- Actuator endpoints (new defaults)
- Observability (Micrometer Tracing integration)
- Virtual threads support (opt-in)

**Enforcement:**
- ADR-STACK-002 must list breaking changes
- Task backlog must include migration tasks for each breaking change

---

## Rule 7: Java 21 Features Adoption

**Constraint:** Target architecture must adopt Java 21 features where beneficial.

**Required Adoption:**
- Virtual threads for I/O-bound operations
- Pattern matching for switch expressions
- Sequenced collections where applicable

**Rationale:**
- Justifies Java 21 migration cost
- Improves performance and code readability

**Enforcement:**
- LLD specs must document Java 21 features used
- Code review validates adoption

---

**Last Updated:** 2026-12-10  
**Owner:** Modernization Pipeline
