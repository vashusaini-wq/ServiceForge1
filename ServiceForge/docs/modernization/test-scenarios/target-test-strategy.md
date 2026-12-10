# Target Test Strategy

**Generated:** 2026-12-10  
**Scope:** Modernization testing approach

---

## Functional Tests

### Unit Tests
**Target Coverage:** 85%+ (backend), 85%+ (frontend)  
**Tools:** JUnit 5 + Mockito (backend), Jasmine + Karma (frontend)

**Scope:**
- Service layer logic (TechnicianAvailabilityService, PartsReservationService, ChatOrchestrator)
- Controller validation and error handling
- Repository queries
- Angular components and services

**Baseline:** E1 has 60% backend coverage, 0% frontend coverage

---

### Integration Tests
**Target:** All REST endpoints  
**Tools:** Spring Boot Test + TestRestTemplate

**Scope:**
- ReservationController (single + batch)
- TechnicianController (availability + booking)
- ChatController (turn + proposals)
- Database transactions and constraints
- Pessimistic locking behavior

**Baseline:** E1 has partial integration tests (PartsReservationServiceTest)

---

### E2E Tests
**Target:** All user flows  
**Tools:** Playwright

**Scope:**
- Technician availability calendar (view, book, conflict)
- Chat interface (query, proposal, confirm, cancel)
- Error handling and loading states

**Baseline:** E1 has zero E2E tests

---

## Non-Functional Requirements Tests

### Performance Tests
**Target:** P95 < 500ms, P99 < 1000ms  
**Tools:** JMeter or Gatling

**Scenarios:**
- 50 concurrent users
- 100 requests per second
- Mixed workload (70% reads, 30% writes)

**Metrics:**
- Response time (P50, P95, P99)
- Throughput (RPS)
- Error rate (< 0.1%)

**Baseline:** No existing performance tests

---

### Concurrency Tests
**Target:** No overselling, no deadlocks  
**Tools:** JUnit 5 + ExecutorService

**Scenarios:**
- Concurrent single reservations (last unit)
- Concurrent batch reservations (overlapping parts)
- Concurrent job bookings (same technician)

**Baseline:** E1 has pessimistic locking (tested manually)

---

### Load Tests
**Target:** System stability under sustained load  
**Tools:** JMeter or Gatling

**Scenarios:**
- Sustained load (50 users, 30 minutes)
- Spike test (0 → 100 users in 1 minute)
- Soak test (10 users, 4 hours)

**Metrics:**
- Memory usage (< 80% heap)
- CPU usage (< 70%)
- Database connections (< 80% pool)

**Baseline:** No existing load tests

---

## Compliance Tests

### Security Tests
**Target:** Zero critical/high vulnerabilities  
**Tools:** OWASP ZAP, npm audit, Gitleaks

**Scope:**
- Dependency vulnerabilities (npm audit)
- SQL injection, XSS, CSRF (OWASP ZAP)
- Secrets in code (Gitleaks)
- Security headers (HSTS, CSP, X-Frame-Options)

**Baseline:** E1 has 8 CVEs (4 high, 4 moderate)

---

### Database Integrity Tests
**Target:** All constraints enforced  
**Tools:** JUnit 5 + Spring Boot Test

**Scope:**
- CHECK constraints (quantity > 0, start_time < end_time)
- NOT NULL constraints
- Foreign key constraints
- Unique constraints (requestId)

**Baseline:** E1 has database constraints (tested manually)

---

## Equivalence Harness (Target → Legacy Parity)

### Approach
**Goal:** Verify modernized system produces identical results to E1 baseline

**Method:**
1. Capture E1 baseline outputs (API responses, database state)
2. Run identical inputs through modernized system
3. Compare outputs (JSON diff, database diff)
4. Flag discrepancies for investigation

---

### Test Cases

#### TC-EQ-1: Technician Availability Parity
**Input:** GET /api/technicians/availability?technicianId=1&startTime=...&endTime=...  
**Expected:** Identical time slots (E1 vs Target)

#### TC-EQ-2: Reservation Parity
**Input:** POST /api/jobs/1/reservations (partId, quantity, requestId)  
**Expected:** Identical reservation (id, status, available stock)

#### TC-EQ-3: Batch Reservation Parity
**Input:** POST /api/jobs/1/reservations/batch (multiple lines)  
**Expected:** Identical outcomes (RESERVED, INSUFFICIENT_STOCK, shortQuantity)

#### TC-EQ-4: Chat Proposal Parity
**Input:** POST /api/chat/turn (message, context)  
**Expected:** Identical proposal (requestId, jobId, sku, quantity, expiresAt)

#### TC-EQ-5: Idempotency Parity
**Input:** Same requestId submitted twice  
**Expected:** Identical behavior (return original, no duplicate)

---

### Exclusions
- **Timestamps:** Ignore created_at, expiresAt (time-dependent)
- **UUIDs:** Ignore reservation IDs (non-deterministic)
- **OpenAI Responses:** Ignore exact message text (non-deterministic)

---

### Acceptance Criteria
- **100% parity** for deterministic operations (availability, reservation, batch)
- **Functional parity** for non-deterministic operations (chat proposals)
- **Zero regressions** in business logic

---

## Test Execution Plan

### Sprint 1-2: Foundation
- Security tests (npm audit, OWASP ZAP)
- Database integrity tests

### Sprint 3-4: Backend
- Unit tests (85%+ coverage)
- Integration tests (all endpoints)
- Concurrency tests

### Sprint 5-6: Frontend + E2E
- Frontend unit tests (85%+ coverage)
- E2E tests (all user flows)
- Performance tests (50 users, 100 RPS)
- Load tests (sustained, spike, soak)

### Sprint 6: Final Validation
- Equivalence harness (Target → E1 parity)
- Security audit + penetration test

---

**Total Test Cases:** 150+ (unit + integration + E2E + NFR + compliance)
