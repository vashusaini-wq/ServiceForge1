# Modernization Plan - ServiceForge Stack Migration

**Generated:** 2026-12-10  
**Timeline:** 22 weeks (5.5 sprints × 4 weeks)  
**Strategy:** Phased rewrite with behavioral equivalence validation  
**Risk Level:** HIGH

---

## 1. Executive Summary

**Migration Scope:** Complete stack migration from Java 17 + Spring Boot 3 + Angular 17 to Java 21 + Spring Boot 4 + React 18+

**Current State (E1 Baseline):**
- 3 features (Technician Availability, Parts Reservation, Chat Interface)
- 11 REST endpoints, 3 MCP tools
- 5 database tables (PostgreSQL 15)
- Angular 17 frontend with 3 components

**Target State (E2 Goal):**
- Same 3 features with behavioral equivalence
- Java 21 LTS with virtual threads, pattern matching
- Spring Boot 4 with new observability, security
- React 18+ with TypeScript, Vite, Zustand
- PostgreSQL 16+ (in-place upgrade)

**Migration Strategy:** 0% lift-and-shift, 94.4% rewrite, 5.6% automated transform

**Timeline Breakdown:**
- Sprint 1-2 (8 weeks): Backend migration + database upgrade
- Sprint 3-4 (8 weeks): Frontend rewrite + integration
- Sprint 5 (4 weeks): Testing + equivalence validation
- Sprint 6 (2 weeks): Production deployment + buffer

**Total Effort:** 120-140 developer-days (parallelized to 22 weeks with 2-3 developers)

---

## 2. Migration Phases

### Phase 1: Foundation (Weeks 1-2)

**Goal:** Set up target stack infrastructure and ADRs

**Deliverables:**
- ADR-STACK-001: Java 21 Migration (approved)
- ADR-STACK-002: Spring Boot 4 Migration (approved)
- ADR-STACK-003: Angular → React Migration (approved)
- ADR-STACK-004: Build Tool Strategy (approved)
- Target project structure (Maven + Vite)
- PostgreSQL 16 upgrade (dev environment)
- CI/CD pipeline updates (GitHub Actions)

**Tasks:**
- Write and approve 4 stack ADRs
- Create target backend project (Java 21 + Spring Boot 4)
- Create target frontend project (React 18 + Vite)
- Upgrade PostgreSQL 15 → 16 (dev)
- Update CI/CD for dual-stack builds

**Effort:** 10 days  
**Risks:** ADR approval delays, PostgreSQL upgrade issues

---

### Phase 2: Backend Migration (Weeks 3-10)

**Goal:** Migrate backend to Java 21 + Spring Boot 4 with behavioral equivalence

#### Sprint 1: Core Services (Weeks 3-6)

**Deliverables:**
- Migrated entity classes (Technician, Job, Part, Reservation)
- Migrated repositories (5 repositories)
- Migrated TechnicianAvailabilityService
- Migrated PartsReservationService
- Unit tests passing (behavioral equivalence)

**Tasks:**
- Rewrite entities with Hibernate 6.6 annotations
- Rewrite repositories with Spring Data JPA updates
- Rewrite TechnicianAvailabilityService with Java 21 virtual threads
- Rewrite PartsReservationService with pattern matching
- Port unit tests (JUnit 5 → JUnit 5, no changes)
- Run equivalence harness (E1 baseline vs E2 target)

**Effort:** 25 days  
**Risks:** Hibernate 6.6 locking behavior changes, virtual threads debugging

---

#### Sprint 2: Controllers + Integration (Weeks 7-10)

**Deliverables:**
- Migrated TechnicianController
- Migrated ReservationController
- Migrated ChatOrchestrator (if exists)
- Integration tests passing
- REST API equivalence validated

**Tasks:**
- Rewrite controllers with Spring Boot 4 validation
- Update security configuration (SecurityFilterChain)
- Update actuator endpoints
- Port integration tests
- Run API equivalence tests (E1 vs E2)

**Effort:** 20 days  
**Risks:** Spring Boot 4 breaking changes, security config issues

---

### Phase 3: Frontend Rewrite (Weeks 11-18)

**Goal:** Rewrite Angular frontend to React with behavioral equivalence

#### Sprint 3: Core Components (Weeks 11-14)

**Deliverables:**
- React project structure (Vite + TypeScript)
- AppComponent → App.tsx (root component)
- TechnicianCalendarComponent → TechnicianCalendar.tsx
- TechnicianService → useTechnicianApi hook
- React Router setup
- Material-UI integration

**Tasks:**
- Create Vite project with TypeScript 5.8
- Rewrite AppComponent as functional component
- Rewrite TechnicianCalendarComponent with React Hook Form
- Rewrite TechnicianService as custom hook with Axios
- Set up React Router 7
- Integrate Material-UI 6
- Write component tests (Vitest + React Testing Library)

**Effort:** 25 days  
**Risks:** React learning curve, Material-UI migration issues

---

#### Sprint 4: Chat + State Management (Weeks 15-18)

**Deliverables:**
- ChatComponent → Chat.tsx
- ChatService → useChatApi hook
- Zustand store for chat state
- Proposal confirmation UI
- Frontend equivalence validated

**Tasks:**
- Rewrite ChatComponent with Zustand
- Rewrite ChatService as custom hook
- Implement proposal state management
- Write chat component tests
- Run frontend equivalence tests (E1 vs E2)

**Effort:** 20 days  
**Risks:** Zustand state management complexity, chat UI edge cases

---

### Phase 4: Integration + Testing (Weeks 19-22)

**Goal:** End-to-end integration and behavioral equivalence validation

#### Sprint 5: Integration (Weeks 19-20)

**Deliverables:**
- Backend + Frontend integrated
- MCP server updated for new backend
- End-to-end tests passing
- Performance benchmarks (E1 vs E2)

**Tasks:**
- Wire React frontend to Spring Boot 4 backend
- Update MCP server for new API contracts
- Write end-to-end tests (Playwright)
- Run performance benchmarks (JMeter)
- Document performance improvements (virtual threads)

**Effort:** 15 days  
**Risks:** Integration issues, performance regressions

---

#### Sprint 6: Equivalence Validation (Weeks 21-22)

**Deliverables:**
- Behavioral equivalence report (E1 vs E2)
- Regression test suite passing
- Production deployment plan
- Rollback plan

**Tasks:**
- Run full equivalence harness (all features)
- Fix any behavioral differences
- Document known differences (if any)
- Write production deployment runbook
- Write rollback runbook

**Effort:** 10 days  
**Risks:** Behavioral differences found late, deployment issues

---

## 3. Epic Breakdown

### EPIC-1: Backend Migration (50 tasks, 55 days)

**Scope:** Java 21 + Spring Boot 4 + Hibernate 6.6

**Sub-Epics:**
- EPIC-1.1: Entity Migration (10 tasks, 10 days)
- EPIC-1.2: Repository Migration (8 tasks, 8 days)
- EPIC-1.3: Service Migration (15 tasks, 20 days)
- EPIC-1.4: Controller Migration (12 tasks, 12 days)
- EPIC-1.5: Integration Testing (5 tasks, 5 days)

**Critical Path:** Service Migration → Controller Migration → Integration Testing

---

### EPIC-2: Frontend Rewrite (40 tasks, 45 days)

**Scope:** React 18 + TypeScript 5.8 + Vite 6

**Sub-Epics:**
- EPIC-2.1: Project Setup (5 tasks, 5 days)
- EPIC-2.2: Component Migration (15 tasks, 20 days)
- EPIC-2.3: Service Migration (10 tasks, 10 days)
- EPIC-2.4: State Management (5 tasks, 5 days)
- EPIC-2.5: Testing (5 tasks, 5 days)

**Critical Path:** Project Setup → Component Migration → State Management → Testing

---

### EPIC-3: Integration (15 tasks, 15 days)

**Scope:** Backend + Frontend + MCP integration

**Sub-Epics:**
- EPIC-3.1: API Integration (5 tasks, 5 days)
- EPIC-3.2: MCP Server Update (3 tasks, 3 days)
- EPIC-3.3: End-to-End Testing (5 tasks, 5 days)
- EPIC-3.4: Performance Testing (2 tasks, 2 days)

**Critical Path:** API Integration → End-to-End Testing

---

### EPIC-4: Production (10 tasks, 10 days)

**Scope:** Deployment, monitoring, rollback

**Sub-Epics:**
- EPIC-4.1: Deployment Automation (3 tasks, 3 days)
- EPIC-4.2: Monitoring Setup (3 tasks, 3 days)
- EPIC-4.3: Rollback Plan (2 tasks, 2 days)
- EPIC-4.4: Documentation (2 tasks, 2 days)

**Critical Path:** Deployment Automation → Monitoring Setup

---

## 4. Resource Plan

**Team Size:** 2-3 developers

**Roles:**
- Backend Developer (Java 21 + Spring Boot 4)
- Frontend Developer (React 18 + TypeScript)
- Full-Stack Developer (Integration + Testing)

**Parallelization:**
- Weeks 3-10: Backend migration (1-2 devs)
- Weeks 11-18: Frontend rewrite (1-2 devs, can overlap with backend)
- Weeks 19-22: Integration + testing (all devs)

**Total Effort:** 125 developer-days  
**Parallelized Timeline:** 22 weeks (with 2-3 devs)

---

## 5. Known Gaps

### Technical Gaps

1. **Hibernate 6.6 Locking Behavior:** Pessimistic locking in PartsReservationService may behave differently. Requires extensive concurrency testing.

2. **Spring Boot 4 Security:** SecurityFilterChain API changes not fully documented. May require trial-and-error.

3. **React State Management:** Zustand is new to the team. Learning curve expected.

4. **Virtual Threads:** Java 21 virtual threads are new. Performance tuning required.

5. **Vite Build:** Vite is new to the team. Build configuration may require iteration.

---

### Process Gaps

1. **ADR Approval:** 4 stack ADRs must be approved before implementation. Approval delays will push timeline.

2. **Equivalence Harness:** E1 baseline tests must be comprehensive. Gaps in baseline will delay equivalence validation.

3. **Performance Benchmarks:** No existing performance benchmarks. Must establish E1 baseline first.

4. **Rollback Plan:** No existing rollback plan. Must be written before production deployment.

---

### Knowledge Gaps

1. **Java 21 Features:** Team has limited experience with virtual threads, pattern matching.

2. **Spring Boot 4:** Team has no experience with Spring Boot 4. Training required.

3. **React Hooks:** Team has limited React experience. Training required.

4. **Zustand:** Team has no Zustand experience. Training required.

---

## 6. Success Criteria

### Functional Equivalence

✅ All 3 features work identically to E1 baseline  
✅ All 11 REST endpoints return same responses  
✅ All 3 MCP tools work identically  
✅ All business rules preserved (45-min buffer, idempotency, etc.)

---

### Performance

✅ Response times ≤ E1 baseline (or better with virtual threads)  
✅ Throughput ≥ E1 baseline  
✅ Database query performance ≥ E1 baseline

---

### Quality

✅ Test coverage ≥ E1 baseline (currently ~80%)  
✅ No critical bugs in production  
✅ No data loss or corruption

---

### Timeline

✅ Deployment within 22 weeks  
✅ No more than 2 weeks buffer used

---

## 7. Risk Mitigation

See `risk-register.md` for detailed risk analysis and mitigation strategies.

---

## 8. Next Steps

1. ✅ **Approve this plan** (human approval required)
2. ⏭️ **Write 4 stack ADRs** (ADR-STACK-001 through ADR-STACK-004)
3. ⏭️ **Approve ADRs** (human approval required)
4. ⏭️ **Generate task backlog** (see `task-backlog.md`)
5. ⏭️ **Begin Phase 1** (Foundation)

---

**Generated by:** modernization-planner agent  
**Validation Status:** ✅ Timeline ≥ 20 weeks (Rule 4 enforced)  
**Ready for:** Human approval + ADR generation
