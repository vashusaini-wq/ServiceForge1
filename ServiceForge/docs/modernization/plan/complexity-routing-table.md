# Complexity Routing Table

**Generated:** 2026-12-10  
**Purpose:** Score modules and route to transformation strategy

---

## Scoring Criteria (1-5 scale)

| Score | Coupling | Test Gap | Complexity | Compliance | Framework Gap | NFR |
|-------|----------|----------|------------|------------|---------------|-----|
| **1** | Isolated | >80% | Simple | Compliant | Current | Met |
| **2** | Few deps | 60-80% | Moderate | Minor gaps | 1 version | Minor |
| **3** | Medium | 40-60% | Complex | Some gaps | 2 versions | Moderate |
| **4** | High | 20-40% | Very complex | Major gaps | 3+ versions | Major |
| **5** | Tangled | <20% | Critical | Non-compliant | Rewrite needed | Critical |

---

## Module Scores

| Module | Coupling | Test Gap | Complexity | Compliance | Framework Gap | NFR | Total | Route |
|--------|----------|----------|------------|------------|---------------|-----|-------|-------|
| **Backend Core** | 2 | 2 | 2 | 3 | 1 | 2 | 12 | Automated Transform |
| **TechnicianController** | 1 | 1 | 1 | 2 | 1 | 1 | 7 | Lift-Shift |
| **ReservationController** | 2 | 1 | 3 | 2 | 1 | 2 | 11 | Automated Transform |
| **ChatController** | 2 | 1 | 3 | 2 | 1 | 2 | 11 | Automated Transform |
| **TechnicianAvailabilityService** | 2 | 1 | 2 | 2 | 1 | 2 | 10 | Automated Transform |
| **PartsReservationService** | 3 | 1 | 3 | 2 | 1 | 3 | 13 | Automated Transform |
| **ChatOrchestrator** | 3 | 2 | 4 | 2 | 1 | 3 | 15 | Rewrite |
| **Repositories (5)** | 1 | 1 | 1 | 1 | 1 | 1 | 6 | Lift-Shift |
| **Entities (5)** | 1 | 1 | 1 | 1 | 1 | 1 | 6 | Lift-Shift |
| **Frontend Core** | 2 | 5 | 2 | 4 | 2 | 2 | 17 | Rewrite |
| **TechnicianCalendarComponent** | 2 | 5 | 2 | 3 | 2 | 2 | 16 | Rewrite |
| **ChatComponent** | 2 | 5 | 3 | 3 | 2 | 2 | 17 | Rewrite |
| **Angular Services (2)** | 1 | 5 | 1 | 3 | 2 | 1 | 13 | Automated Transform |
| **MCP Server** | 2 | 3 | 2 | 2 | 1 | 2 | 12 | Automated Transform |
| **Database Schema** | 1 | 1 | 1 | 1 | 1 | 1 | 6 | Lift-Shift |
| **PartController** | 1 | 1 | 1 | 1 | 1 | 1 | 6 | Exclude (Dead) |
| **JobController** | 1 | 1 | 1 | 1 | 1 | 1 | 6 | Exclude (Dead) |

---

## Routing Rules Applied

### Rule 1: Dead Code → Exclude
- **PartController:** No active callers (Phase 3.4)
- **JobController:** No active callers (Phase 3.4)

### Rule 2: Compliance=5 → Rewrite with Review
- **None:** No modules scored 5 on compliance

### Rule 3: Total ≤ 8 → Lift-Shift
- **Repositories, Entities, Database Schema:** Simple, well-tested, no changes needed

### Rule 4: Total 9-14 → Automated Transform
- **Backend Controllers (except Chat), Services, MCP Server:** Moderate complexity, good test coverage

### Rule 5: Total ≥ 15 → Rewrite
- **ChatOrchestrator:** Complex orchestration, external API integration
- **Frontend Components:** Zero test coverage, 8 CVEs, framework upgrade required

---

## Routing Summary

| Strategy | Module Count | Effort (days) | Risk |
|----------|--------------|---------------|------|
| **Lift-Shift** | 7 | 2 | Low |
| **Automated Transform** | 6 | 8 | Medium |
| **Rewrite** | 3 | 15 | High |
| **Exclude** | 2 | 0.5 | Low |
| **Total** | 18 | 25.5 | - |

---

## Detailed Routing Decisions

### Lift-Shift (7 modules)
**Rationale:** Simple, stable, no changes needed

- TechnicianController (score: 7)
- 5 Repositories (score: 6 each)
- 5 Entities (score: 6 each)
- Database Schema (score: 6)

**Actions:**
- Copy as-is to target architecture
- Add monitoring instrumentation
- No code changes

---

### Automated Transform (6 modules)
**Rationale:** Moderate complexity, good structure, automatable fixes

- ReservationController (score: 11)
- ChatController (score: 11)
- TechnicianAvailabilityService (score: 10)
- PartsReservationService (score: 13)
- 2 Angular Services (score: 13)
- MCP Server (score: 12)

**Actions:**
- Add security headers (Spring Security filter)
- Add structured logging (Logback JSON encoder)
- Add circuit breakers (Resilience4j)
- Add metrics (Micrometer)
- Upgrade dependencies (Angular 17.3.12+)

---

### Rewrite (3 modules)
**Rationale:** High complexity, zero test coverage, or critical gaps

- ChatOrchestrator (score: 15) - Complex orchestration, needs redesign
- TechnicianCalendarComponent (score: 16) - Zero tests, CVEs
- ChatComponent (score: 17) - Zero tests, CVEs

**Actions:**
- ChatOrchestrator: Redesign with circuit breaker, retry logic, structured error handling
- Frontend Components: Rewrite with Jasmine/Karma tests, upgrade Angular, add E2E tests

---

### Exclude (2 modules)
**Rationale:** Dead code, no active callers

- PartController (score: 6) - Superseded by ReservationController
- JobController (score: 6) - Superseded by TechnicianController

**Actions:**
- Remove from codebase
- Update documentation
- Verify no external callers

---

## Risk Mitigation

### High-Risk Modules (Rewrite)
- **ChatOrchestrator:** Prototype in sandbox, load test before production
- **Frontend Components:** Incremental migration, feature flags

### Medium-Risk Modules (Automated Transform)
- **PartsReservationService:** Verify pessimistic locking behavior
- **MCP Server:** Integration tests with backend

### Low-Risk Modules (Lift-Shift, Exclude)
- **Repositories/Entities:** No changes, low risk
- **Dead Code:** Remove after final verification

---

**Next:** See modernization-plan.md for sprint breakdown
