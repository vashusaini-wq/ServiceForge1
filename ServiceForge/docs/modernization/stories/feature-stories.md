# Feature Stories - React + Spring Boot 4 Migration

**Generated:** 2026-12-10  
**Purpose:** Migration stories for all 3 features (Technician Availability, Parts Reservation, Chat Interface)  
**Total Stories:** 10

---

## Story 1: Migrate Technician List Backend

**ID:** M-001  
**Title:** Migrate Technician List Endpoint to Spring Boot 4  
**Feature:** Feature 1 - Technician Availability  
**Migration Type:** Backend Rewrite  

**Description:**  
Migrate `GET /api/technicians` endpoint from Spring Boot 3 to Spring Boot 4. Adopt new controller patterns, virtual threads, and observability.

**Acceptance Criteria:**  
- AC-F1-UC1.1-1: Returns list of all technicians (reuse E1 baseline)
- AC-F1-UC1.1-2: Returns empty array when no technicians exist
- AC-NEW-1: Response time < 100ms (virtual threads)
- AC-NEW-2: Metrics exposed via Micrometer Observation API

**Modules:**  
- Backend: `TechnicianController` → `TechnicianController` (Spring Boot 4)
- Backend: `TechnicianAvailabilityService` → `TechnicianAvailabilityService` (Java 21)
- Backend: `TechnicianRepository` → `TechnicianRepository` (Hibernate 6.6)

**Component Mapping:**  
- `TechnicianController.java` (Spring Boot 3) → `TechnicianController.java` (Spring Boot 4)

---

## Story 2: Migrate Technician Calendar Frontend

**ID:** M-002  
**Title:** Migrate Technician Calendar Component to React  
**Feature:** Feature 1 - Technician Availability  
**Migration Type:** Frontend Rewrite  

**Description:**  
Rewrite `TechnicianCalendarComponent` (Angular) as `TechnicianCalendar.tsx` (React). Use React Hook Form for booking, Material-UI for date pickers, React Query for API calls.

**Acceptance Criteria:**  
- AC-F1-UC1.2-1: Displays technician's jobs in calendar view (reuse E1 baseline)
- AC-F1-UC1.4-1: Books job with validation (reuse E1 baseline)
- AC-F1-UC1.4-2: Shows conflict error when overlapping (reuse E1 baseline)
- AC-NEW-3: HMR < 100ms (Vite)
- AC-NEW-4: Component tests with React Testing Library

**Modules:**  
- Frontend: `TechnicianCalendarComponent` (Angular) → `TechnicianCalendar.tsx` (React)
- Frontend: `TechnicianService` (Angular) → `useTechnicians` hook (React Query)

**Component Mapping:**  
- `technician-calendar.component.ts` → `TechnicianCalendar.tsx`
- `technician.service.ts` → `hooks/useTechnicians.ts`

---

## Story 3: Migrate Availability Check Backend

**ID:** M-003  
**Title:** Migrate Availability Check Endpoint to Spring Boot 4  
**Feature:** Feature 1 - Technician Availability  
**Migration Type:** Backend Rewrite  

**Description:**  
Migrate `GET /api/technicians/availability` endpoint. Preserve 45-minute travel buffer logic, adopt Java 21 pattern matching for time calculations.

**Acceptance Criteria:**  
- AC-F1-UC1.3-1: Returns available time slots (reuse E1 baseline)
- AC-F1-UC1.3-2: Excludes reserved intervals with 45-min buffer (reuse E1 baseline)
- AC-F1-UC1.3-3: Validates time range (start < end) (reuse E1 baseline)
- AC-NEW-5: Uses Java 21 pattern matching for time logic

**Modules:**  
- Backend: `TechnicianController.getAvailability()` → Spring Boot 4 version
- Backend: `TechnicianAvailabilityService.getAvailableSlots()` → Java 21 version

**Component Mapping:**  
- `TechnicianController.getAvailability()` (Spring Boot 3) → `TechnicianController.getAvailability()` (Spring Boot 4)

---

## Story 4: Migrate Parts Reservation Backend

**ID:** M-004  
**Title:** Migrate Parts Reservation Endpoints to Spring Boot 4  
**Feature:** Feature 2 - Parts Reservation  
**Migration Type:** Backend Rewrite  

**Description:**  
Migrate `POST /api/jobs/{jobId}/reservations` and batch endpoint. Preserve pessimistic locking, idempotency, deterministic locking order. Adopt Java 21 virtual threads for I/O.

**Acceptance Criteria:**  
- AC-F2-UC2.3-1: Reserves part with sufficient stock (reuse E1 baseline)
- AC-F2-UC2.3-2: Rejects insufficient stock (reuse E1 baseline)
- AC-F2-UC2.3-3: Enforces idempotency (same requestId) (reuse E1 baseline)
- AC-F2-UC2.4-1: Batch reserves multiple parts (reuse E1 baseline)
- AC-F2-UC2.4-2: Prevents deadlocks (alphabetical locking) (reuse E1 baseline)
- AC-NEW-6: Concurrency tests pass with virtual threads

**Modules:**  
- Backend: `ReservationController` → Spring Boot 4 version
- Backend: `PartsReservationService` → Java 21 version (virtual threads)
- Backend: `PartRepository` → Hibernate 6.6 version (pessimistic locking)

**Component Mapping:**  
- `ReservationController.java` (Spring Boot 3) → `ReservationController.java` (Spring Boot 4)
- `PartsReservationService.java` (Java 17) → `PartsReservationService.java` (Java 21)

---

## Story 5: Migrate Chat Interface Frontend

**ID:** M-005  
**Title:** Migrate Chat Component to React  
**Feature:** Feature 3 - Chat Interface  
**Migration Type:** Frontend Rewrite  

**Description:**  
Rewrite `ChatComponent` (Angular) as `Chat.tsx` (React). Use Zustand for chat state (message history, pending proposals), Material-UI for message bubbles.

**Acceptance Criteria:**  
- AC-F3-UC3.1-1: Sends message and displays response (reuse E1 baseline)
- AC-F3-UC3.1-2: Displays pending proposal (reuse E1 baseline)
- AC-F3-UC3.2-1: Confirms proposal and reserves part (reuse E1 baseline)
- AC-F3-UC3.3-1: Cancels proposal (reuse E1 baseline)
- AC-NEW-7: Chat state persists across component remounts (Zustand)

**Modules:**  
- Frontend: `ChatComponent` (Angular) → `Chat.tsx` (React)
- Frontend: `ChatService` (Angular) → `useChatTurn` hook (React Query)
- Frontend: State management → Zustand store

**Component Mapping:**  
- `chat.component.ts` → `Chat.tsx`
- `chat.service.ts` → `hooks/useChatTurn.ts`
- RxJS state → `stores/chatStore.ts` (Zustand)

---

## Story 6: Migrate Chat Orchestrator Backend

**ID:** M-006  
**Title:** Migrate Chat Orchestrator to Spring Boot 4  
**Feature:** Feature 3 - Chat Interface  
**Migration Type:** Backend Rewrite  

**Description:**  
Migrate `ChatOrchestrator` to Spring Boot 4. Adopt Java 21 virtual threads for OpenAI API calls, improve error handling for external API failures.

**Acceptance Criteria:**  
- AC-F3-UC3.1-3: Calls OpenAI API with context (reuse E1 baseline)
- AC-F3-UC3.1-4: Stores pending proposal (reuse E1 baseline)
- AC-NEW-8: OpenAI API calls use virtual threads (non-blocking)
- AC-NEW-9: Graceful degradation when OpenAI unavailable

**Modules:**  
- Backend: `ChatOrchestrator` → Java 21 version (virtual threads)
- Backend: `OpenAiChatClient` → Java 21 version (virtual threads)

**Component Mapping:**  
- `ChatOrchestrator.java` (Java 17) → `ChatOrchestrator.java` (Java 21)

---

## Story 7: Migrate Entity Models to Java 21

**ID:** M-007  
**Title:** Migrate JPA Entities to Hibernate 6.6  
**Feature:** All Features  
**Migration Type:** Backend Rewrite  

**Description:**  
Update all JPA entities (`Technician`, `Job`, `Part`, `Reservation`, `ChatPendingReservation`) for Hibernate 6.6 compatibility. Adopt Java 21 records for DTOs.

**Acceptance Criteria:**  
- AC-NEW-10: All entities compatible with Hibernate 6.6
- AC-NEW-11: DTOs use Java 21 records (immutable)
- AC-NEW-12: Lazy loading works correctly (no N+1 queries)
- AC-NEW-13: Database constraints preserved (CHECK, FK)

**Modules:**  
- Backend: All entity classes → Hibernate 6.6 annotations
- Backend: All DTOs → Java 21 records

**Component Mapping:**  
- `Technician.java`, `Job.java`, `Part.java`, `Reservation.java` → Hibernate 6.6 versions
- `TechnicianDTO.java` → `TechnicianDTO` record

---

## Story 8: Migrate Build Pipeline to Vite

**ID:** M-008  
**Title:** Replace Angular CLI with Vite  
**Feature:** All Features  
**Migration Type:** Frontend Build Rewrite  

**Description:**  
Replace Angular CLI + Webpack with Vite 6.x. Configure HMR, proxy to backend, TypeScript strict mode, ESLint, Prettier.

**Acceptance Criteria:**  
- AC-NEW-14: Dev server starts < 2s (Vite)
- AC-NEW-15: HMR < 100ms (Vite)
- AC-NEW-16: Production build < 30s (Vite)
- AC-NEW-17: TypeScript strict mode enabled (no `any` types)

**Modules:**  
- Frontend: `angular.json` → `vite.config.ts`
- Frontend: `webpack.config.js` → removed
- Frontend: `tsconfig.json` → strict mode

**Component Mapping:**  
- `angular.json` → `vite.config.ts`
- `package.json` scripts → Vite scripts

---

## Story 9: Add Observability to Backend

**ID:** M-009  
**Title:** Add Micrometer Observation API to All Endpoints  
**Feature:** All Features  
**Migration Type:** Backend Enhancement  

**Description:**  
Add Micrometer Observation API to all REST endpoints. Expose metrics for Prometheus, traces for Zipkin, structured logs for Grafana.

**Acceptance Criteria:**  
- AC-NEW-18: All endpoints expose metrics (request count, latency, errors)
- AC-NEW-19: Traces include span IDs (distributed tracing)
- AC-NEW-20: Logs are JSON structured (Logback)
- AC-NEW-21: Actuator endpoints secured (Spring Security)

**Modules:**  
- Backend: All controllers → add `@Observed` annotation
- Backend: `application.yml` → enable observability

**Component Mapping:**  
- All `*Controller.java` → add observability

---

## Story 10: Equivalence Harness

**ID:** M-010  
**Title:** Build E1 vs E2 Equivalence Test Harness  
**Feature:** All Features  
**Migration Type:** Testing Infrastructure  

**Description:**  
Build test harness to run identical requests against E1 (Angular + Spring Boot 3) and E2 (React + Spring Boot 4), compare responses for behavioral equivalence.

**Acceptance Criteria:**  
- AC-NEW-22: Harness runs all E1 regression tests against E2
- AC-NEW-23: Response comparison ignores timestamps, IDs
- AC-NEW-24: Harness reports differences (schema, values, errors)
- AC-NEW-25: Harness runs in CI/CD pipeline

**Modules:**  
- Testing: `equivalence-harness/` (new)
- Testing: `e1-baseline-tests/` (from E1 regression baseline)

**Component Mapping:**  
- New: `equivalence-harness/runner.ts`
- New: `equivalence-harness/comparator.ts`

---

## Story Summary

| Story | Feature | Type | Effort (days) |
|-------|---------|------|---------------|
| M-001 | Feature 1 | Backend | 2-3 |
| M-002 | Feature 1 | Frontend | 3-4 |
| M-003 | Feature 1 | Backend | 2-3 |
| M-004 | Feature 2 | Backend | 4-5 |
| M-005 | Feature 3 | Frontend | 3-4 |
| M-006 | Feature 3 | Backend | 3-4 |
| M-007 | All | Backend | 2-3 |
| M-008 | All | Frontend | 2-3 |
| M-009 | All | Backend | 2-3 |
| M-010 | All | Testing | 3-4 |
| **Total** | | | **26-36 days** |

---

## Migration Dependency Order

```
Phase 1: Foundation (M-007, M-008)
  ↓
Phase 2: Feature 1 Backend (M-001, M-003)
  ↓
Phase 3: Feature 1 Frontend (M-002)
  ↓
Phase 4: Feature 2 Backend (M-004)
  ↓
Phase 5: Feature 3 (M-005, M-006)
  ↓
Phase 6: Observability (M-009)
  ↓
Phase 7: Equivalence Testing (M-010)
```

---

**Deliverable:** 10 migration stories covering all 3 features  
**Validation:** ✅ All Angular components mapped to React  
**Validation:** ✅ All Spring Boot 3 controllers mapped to Spring Boot 4  
**Validation:** ✅ Equivalence harness covers all user-facing behavior
