# Task Backlog

**Generated:** 2026-12-10  
**Total Tasks:** 30  
**Total Effort:** 51 days

---

## Sprint 1: Security Hardening + Dead Code Removal

### T1.1: Upgrade Angular to 17.3.12+
**Epic:** EPIC-1 Security  
**Modules:** Frontend Core, TechnicianCalendarComponent, ChatComponent  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- npm audit shows 0 vulnerabilities
- All components render correctly
- No console errors

**Evidence:**
- npm audit output (before/after)
- Screenshot of working UI

---

### T1.2: Add HTTPS with nginx + Let's Encrypt
**Epic:** EPIC-1 Security  
**Modules:** Backend Core, Frontend Core  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- HTTP requests redirect to HTTPS
- Valid SSL certificate installed
- HSTS header present

**Evidence:**
- curl -I output showing 301 redirect
- SSL Labs report (A+ rating)

---

### T1.3: Migrate Secrets to AWS Secrets Manager
**Epic:** EPIC-1 Security  
**Modules:** Backend Core, docker-compose.yml  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- No secrets in docker-compose.yml
- Backend reads DB password from Secrets Manager
- Gitleaks scan shows 0 secrets

**Evidence:**
- Gitleaks scan output
- Backend startup logs (no plaintext password)

---

### T1.4: Remove Dead Code (PartController, JobController)
**Epic:** EPIC-1 Security  
**Modules:** PartController, JobController  
**Dependencies:** None  
**Estimate:** 0.5 days  
**AC:**
- PartController.java deleted
- JobController.java deleted
- PartsReservationService.getAllAvailability() removed
- TechnicianAvailabilityService.getAllJobs() removed
- TechnicianAvailabilityService.findJob() removed
- All tests pass

**Evidence:**
- Git diff showing deletions
- mvn test output (all green)

---

### T1.5: Add Security Headers (Spring Security)
**Epic:** EPIC-1 Security  
**Modules:** Backend Core  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- HSTS header present (max-age=31536000)
- CSP header present (default-src 'self')
- X-Frame-Options: DENY
- X-Content-Type-Options: nosniff

**Evidence:**
- curl -I output showing headers
- OWASP ZAP scan report

---

## Sprint 2: Observability + Lift-Shift

### T2.1: Add Prometheus + Grafana + Loki Stack
**Epic:** EPIC-2 Observability  
**Modules:** Infrastructure  
**Dependencies:** None  
**Estimate:** 3 days  
**AC:**
- Prometheus scrapes backend metrics
- Grafana dashboard shows system health
- Loki ingests JSON logs

**Evidence:**
- Grafana dashboard screenshot
- Prometheus targets page (all UP)

---

### T2.2: Add Structured JSON Logging (Logback)
**Epic:** EPIC-2 Observability  
**Modules:** Backend Core  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- All logs in JSON format
- Correlation ID in every log entry
- Log level configurable via environment variable

**Evidence:**
- Sample log output (JSON formatted)
- Loki query showing correlation ID

---

### T2.3: Add Spring Boot Actuator Metrics
**Epic:** EPIC-2 Observability  
**Modules:** Backend Core  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- /actuator/health endpoint returns 200
- /actuator/metrics endpoint returns JVM metrics
- /actuator/prometheus endpoint exports metrics

**Evidence:**
- curl /actuator/health output
- Prometheus scrape output

---

### T2.4: Lift-Shift Repositories, Entities, Database Schema
**Epic:** EPIC-2 Observability  
**Modules:** 5 Repositories, 5 Entities, Database Schema  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- All repositories copied as-is
- All entities copied as-is
- Database schema unchanged
- All tests pass

**Evidence:**
- Git diff (no changes to logic)
- mvn test output (all green)

---

### T2.5: Add Health Check Endpoints
**Epic:** EPIC-2 Observability  
**Modules:** Backend Core, MCP Server  
**Dependencies:** T2.3  
**Estimate:** 1 day  
**AC:**
- Backend /actuator/health checks database connection
- MCP server health check (stdio connection test)
- Frontend serves static files (no health check needed)

**Evidence:**
- curl /actuator/health output (database UP)
- MCP client connection test output

---

## Sprint 3: Backend Transforms

### T3.1: Add Resilience4j Circuit Breaker to ChatOrchestrator
**Epic:** EPIC-3 Reliability  
**Modules:** ChatOrchestrator  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- Circuit breaker wraps OpenAI API calls
- Fallback message returned on failure
- Circuit opens after 5 consecutive failures
- Circuit half-opens after 60 seconds

**Evidence:**
- Unit test showing fallback behavior
- Resilience4j metrics in Prometheus

---

### T3.2: Add Retry Logic to MCP Server
**Epic:** EPIC-3 Reliability  
**Modules:** MCP Server  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- Retry 3 times on 5xx errors
- Exponential backoff (1s, 2s, 4s)
- No retry on 4xx errors

**Evidence:**
- Integration test showing retry behavior
- MCP server logs showing retry attempts

---

### T3.3: Add Structured Error Responses (ApiError DTO)
**Epic:** EPIC-3 Reliability  
**Modules:** Backend Core  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- All 4xx/5xx responses return ApiError JSON
- ApiError includes timestamp, path, message, details
- No stack traces in production

**Evidence:**
- curl output showing ApiError JSON
- Unit test verifying error format

---

### T3.4: Add Pessimistic Locking Validation Tests
**Epic:** EPIC-3 Reliability  
**Modules:** PartsReservationService  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- Test concurrent reservations (no overselling)
- Test deterministic lock order (no deadlocks)
- Test idempotency (same requestId)

**Evidence:**
- JUnit test output (all green)
- JaCoCo coverage report (85%+)

---

### T3.5: Add Integration Tests for ReservationController
**Epic:** EPIC-3 Reliability  
**Modules:** ReservationController  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- Test single reservation (happy path + errors)
- Test batch reservation (partial success)
- Test idempotency (409 on conflict)

**Evidence:**
- JUnit test output (all green)
- JaCoCo coverage report (85%+)

---

## Sprint 4: MCP + Database Hardening

### T4.1: Add MCP Integration Tests with Backend
**Epic:** EPIC-3 Reliability  
**Modules:** MCP Server  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- Test get_technician_availability (happy path + errors)
- Test get_part_stock (happy path + errors)
- Test reserve_part_for_job (happy path + errors)

**Evidence:**
- npm test output (all green)
- Coverage report (80%+)

---

### T4.2: Add Database Backup Automation (pg_dump + WAL)
**Epic:** EPIC-3 Reliability  
**Modules:** Database  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- Daily full backup via cron job
- WAL archiving enabled
- Backups stored in S3 (or equivalent)
- Retention: 30 days

**Evidence:**
- Cron job configuration
- S3 bucket listing (backups present)

---

### T4.3: Add Database Restore Testing
**Epic:** EPIC-3 Reliability  
**Modules:** Database  
**Dependencies:** T4.2  
**Estimate:** 1 day  
**AC:**
- Restore from full backup (RTO < 4 hours)
- Point-in-time recovery tested
- Restore procedure documented

**Evidence:**
- Restore test log (success)
- Runbook document

---

### T4.4: Add Connection Pool Monitoring
**Epic:** EPIC-2 Observability  
**Modules:** Backend Core  
**Dependencies:** T2.1  
**Estimate:** 1 day  
**AC:**
- HikariCP metrics exported to Prometheus
- Grafana dashboard shows pool usage
- Alert on pool > 80% for 5 minutes

**Evidence:**
- Grafana dashboard screenshot
- Prometheus alert rule

---

### T4.5: Add Database Migration Rollback Scripts
**Epic:** EPIC-3 Reliability  
**Modules:** Database  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- Rollback script for each Flyway migration
- Rollback tested in dev environment
- Rollback procedure documented

**Evidence:**
- Rollback script files (V*__rollback.sql)
- Rollback test log (success)

---

## Sprint 5: Frontend Rewrite (Part 1)

### T5.1: Write Jasmine/Karma Tests for TechnicianCalendarComponent
**Epic:** EPIC-4 Quality  
**Modules:** TechnicianCalendarComponent  
**Dependencies:** None  
**Estimate:** 3 days  
**AC:**
- Unit tests for all component methods
- Mock TechnicianService
- 80%+ code coverage

**Evidence:**
- npm test output (all green)
- Coverage report (80%+)

---

### T5.2: Refactor TechnicianCalendarComponent (OnPush)
**Epic:** EPIC-4 Quality  
**Modules:** TechnicianCalendarComponent  
**Dependencies:** T5.1  
**Estimate:** 2 days  
**AC:**
- Component uses OnPush change detection
- No direct DOM manipulation
- All state immutable

**Evidence:**
- Code review (OnPush annotation present)
- Unit tests pass (no regressions)

---

### T5.3: Add E2E Tests with Playwright
**Epic:** EPIC-4 Quality  
**Modules:** TechnicianCalendarComponent  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- E2E test for booking a job (happy path)
- E2E test for time conflict (error case)
- E2E test for checking availability

**Evidence:**
- npm run e2e output (all green)
- Playwright test report

---

### T5.4: Add Frontend Error Handling
**Epic:** EPIC-4 Quality  
**Modules:** TechnicianCalendarComponent, ChatComponent  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- HTTP errors show user-friendly messages
- Network errors show retry button
- No console errors

**Evidence:**
- E2E test showing error message
- Screenshot of error UI

---

### T5.5: Add Loading States and Spinners
**Epic:** EPIC-4 Quality  
**Modules:** TechnicianCalendarComponent, ChatComponent  
**Dependencies:** None  
**Estimate:** 1 day  
**AC:**
- Spinner shown during HTTP requests
- Buttons disabled during loading
- Loading state cleared on success/error

**Evidence:**
- Screenshot of loading spinner
- E2E test verifying loading state

---

## Sprint 6: Frontend Rewrite (Part 2) + ChatOrchestrator

### T6.1: Write Jasmine/Karma Tests for ChatComponent
**Epic:** EPIC-4 Quality  
**Modules:** ChatComponent  
**Dependencies:** None  
**Estimate:** 3 days  
**AC:**
- Unit tests for all component methods
- Mock ChatService
- 80%+ code coverage

**Evidence:**
- npm test output (all green)
- Coverage report (80%+)

---

### T6.2: Redesign ChatOrchestrator with Structured Error Handling
**Epic:** EPIC-3 Reliability  
**Modules:** ChatOrchestrator  
**Dependencies:** T3.1  
**Estimate:** 3 days  
**AC:**
- Circuit breaker for OpenAI API
- Retry logic for transient failures
- Structured error responses (ApiError)
- No stack traces in production

**Evidence:**
- Unit test showing error handling
- Integration test with OpenAI API

---

### T6.3: Add E2E Tests for Chat Feature
**Epic:** EPIC-4 Quality  
**Modules:** ChatComponent  
**Dependencies:** T6.1  
**Estimate:** 2 days  
**AC:**
- E2E test for chat turn (happy path)
- E2E test for proposal confirmation
- E2E test for proposal cancellation

**Evidence:**
- npm run e2e output (all green)
- Playwright test report

---

### T6.4: Add Load Tests (50 Users, 100 RPS)
**Epic:** EPIC-4 Quality  
**Modules:** Backend Core  
**Dependencies:** None  
**Estimate:** 2 days  
**AC:**
- Load test with JMeter or Gatling
- 50 concurrent users
- 100 requests per second
- P95 < 500ms, P99 < 1000ms

**Evidence:**
- Load test report (JMeter/Gatling)
- Grafana dashboard during load test

---

### T6.5: Final Security Audit + Penetration Test
**Epic:** EPIC-1 Security  
**Modules:** All  
**Dependencies:** All previous tasks  
**Estimate:** 3 days  
**AC:**
- OWASP ZAP scan (no high/critical findings)
- Manual penetration test (no exploits found)
- Security audit report

**Evidence:**
- OWASP ZAP report
- Penetration test report

---

## Task Summary by Epic

| Epic | Task Count | Effort (days) |
|------|------------|---------------|
| **EPIC-1: Security** | 6 | 9.5 |
| **EPIC-2: Observability** | 5 | 7 |
| **EPIC-3: Reliability** | 10 | 17 |
| **EPIC-4: Quality** | 9 | 17.5 |
| **Total** | 30 | 51 |

---

## Critical Path

1. T1.1 → T1.2 → T1.3 (Security foundation)
2. T2.1 → T2.2 → T2.3 (Observability foundation)
3. T3.1 → T6.2 (ChatOrchestrator redesign)
4. T5.1 → T5.2 → T5.3 (Frontend rewrite)
5. T6.4 → T6.5 (Final validation)

**Total Critical Path:** 25 days (parallel work reduces to 12 weeks)

---

**Next:** See risk-register.md for risk mitigation strategies
