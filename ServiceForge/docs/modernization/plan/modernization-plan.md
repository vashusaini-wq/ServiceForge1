# Modernization Plan

**Generated:** 2026-12-10  
**Duration:** 6 sprints (12 weeks)  
**Team Size:** 2 developers + 1 QA

---

## Migration Strategy

### Approach: Hybrid (Lift-Shift + Transform + Rewrite)

**Rationale:**
- 39% of modules (7/18) are stable → Lift-Shift
- 33% of modules (6/18) need moderate fixes → Automated Transform
- 17% of modules (3/18) need redesign → Rewrite
- 11% of modules (2/18) are dead code → Exclude

**Sequence:**
1. **Sprint 1-2:** Security fixes (P0), dead code removal, lift-shift
2. **Sprint 3-4:** Automated transforms (logging, monitoring, circuit breakers)
3. **Sprint 5-6:** Rewrites (ChatOrchestrator, frontend components)

---

## Sprint Plan (2-week sprints)

### Sprint 1: Security Hardening + Dead Code Removal
**Duration:** 2 weeks  
**Goal:** Fix 8 CVEs, enable HTTPS, remove dead code

**Tasks:**
- T1.1: Upgrade Angular 17.3.0 → 17.3.12+ (fix 8 CVEs)
- T1.2: Add nginx reverse proxy with Let's Encrypt
- T1.3: Migrate secrets to AWS Secrets Manager
- T1.4: Remove PartController + JobController
- T1.5: Add security headers (Spring Security filter)

**Deliverables:**
- Zero CVEs (npm audit clean)
- HTTPS-only communication
- No hardcoded secrets
- 99 lines of dead code removed

**Risk:** Medium (HTTPS config, secrets migration)

---

### Sprint 2: Observability + Lift-Shift
**Duration:** 2 weeks  
**Goal:** Add monitoring, structured logging, lift stable modules

**Tasks:**
- T2.1: Add Prometheus + Grafana + Loki stack
- T2.2: Add structured JSON logging (Logback)
- T2.3: Add Spring Boot Actuator metrics
- T2.4: Lift-shift repositories, entities, database schema
- T2.5: Add health check endpoints

**Deliverables:**
- Prometheus metrics dashboard
- JSON logs with correlation IDs
- Health check endpoints (backend, frontend, MCP)

**Risk:** Low (additive changes)

---

### Sprint 3: Backend Transforms
**Duration:** 2 weeks  
**Goal:** Add circuit breakers, improve error handling

**Tasks:**
- T3.1: Add Resilience4j circuit breaker to ChatOrchestrator
- T3.2: Add retry logic to MCP server
- T3.3: Add structured error responses (ApiError DTO)
- T3.4: Add pessimistic locking validation tests
- T3.5: Add integration tests for ReservationController

**Deliverables:**
- Circuit breaker for OpenAI API
- Retry logic for transient failures
- 85%+ backend test coverage

**Risk:** Medium (circuit breaker config)

---

### Sprint 4: MCP + Database Hardening
**Duration:** 2 weeks  
**Goal:** Harden MCP server, add database backups

**Tasks:**
- T4.1: Add MCP integration tests with backend
- T4.2: Add database backup automation (pg_dump + WAL)
- T4.3: Add database restore testing
- T4.4: Add connection pool monitoring
- T4.5: Add database migration rollback scripts

**Deliverables:**
- MCP integration test suite
- Automated daily backups
- Tested restore procedure (RTO < 4 hours)

**Risk:** Low (infrastructure changes)

---

### Sprint 5: Frontend Rewrite (Part 1)
**Duration:** 2 weeks  
**Goal:** Rewrite TechnicianCalendarComponent with tests

**Tasks:**
- T5.1: Write Jasmine/Karma unit tests for TechnicianCalendarComponent
- T5.2: Refactor component to use OnPush change detection
- T5.3: Add E2E tests with Playwright
- T5.4: Add frontend error handling
- T5.5: Add loading states and spinners

**Deliverables:**
- 80%+ frontend test coverage (TechnicianCalendar)
- E2E test suite (happy path + error cases)

**Risk:** High (zero existing tests, learning curve)

---

### Sprint 6: Frontend Rewrite (Part 2) + ChatOrchestrator
**Duration:** 2 weeks  
**Goal:** Rewrite ChatComponent, redesign ChatOrchestrator

**Tasks:**
- T6.1: Write Jasmine/Karma unit tests for ChatComponent
- T6.2: Redesign ChatOrchestrator with structured error handling
- T6.3: Add E2E tests for chat feature
- T6.4: Add load tests (50 concurrent users, 100 RPS)
- T6.5: Final security audit + penetration test

**Deliverables:**
- 85%+ frontend test coverage (all components)
- ChatOrchestrator with circuit breaker + retry
- Load test results (P95 < 500ms, P99 < 1000ms)
- Security audit report

**Risk:** High (complex orchestration, external API)

---

## EPICs

### EPIC-1: Security Hardening (Sprint 1)
**Goal:** Eliminate all critical/high CVEs, enable HTTPS, secure secrets

**User Story:**
> As a security officer, I want zero critical vulnerabilities so that the system is safe to deploy.

**Acceptance Criteria:**
- npm audit shows 0 vulnerabilities
- All HTTP traffic redirected to HTTPS
- No secrets in code or config files
- Security headers present (HSTS, CSP, X-Frame-Options)

---

### EPIC-2: Observability (Sprint 2)
**Goal:** Add monitoring, logging, alerting for production readiness

**User Story:**
> As an SRE, I want real-time metrics and structured logs so that I can troubleshoot issues quickly.

**Acceptance Criteria:**
- Prometheus metrics exported
- Grafana dashboards for system health + business metrics
- JSON logs with correlation IDs
- Alerting rules configured (error rate, response time, connection pool)

---

### EPIC-3: Reliability (Sprint 3-4)
**Goal:** Add circuit breakers, retries, backups for resilience

**User Story:**
> As a dispatcher, I want the system to handle failures gracefully so that I can continue working.

**Acceptance Criteria:**
- Circuit breaker for OpenAI API (fallback message)
- Retry logic for transient failures
- Database backups automated (daily full + WAL)
- Restore tested (RTO < 4 hours)

---

### EPIC-4: Quality (Sprint 5-6)
**Goal:** Add frontend tests, E2E tests, load tests

**User Story:**
> As a developer, I want comprehensive tests so that I can refactor with confidence.

**Acceptance Criteria:**
- 85%+ backend test coverage (JaCoCo)
- 85%+ frontend test coverage (Karma)
- E2E tests for all user flows (Playwright)
- Load tests pass (50 users, P95 < 500ms)

---

## Known Gaps

### Gap 1: Authentication/Authorization
**Status:** Out of scope (internal-only deployment)  
**Mitigation:** Network-level access control (VPN/firewall)  
**Future:** OAuth2/OIDC if multi-tenant needed

### Gap 2: API Documentation
**Status:** No OpenAPI/Swagger spec  
**Mitigation:** Generate from code annotations (Sprint 3)  
**Future:** API versioning strategy

### Gap 3: Frontend Test Coverage
**Status:** 0% (no tests exist)  
**Mitigation:** Rewrite with tests (Sprint 5-6)  
**Future:** Maintain 80%+ coverage

### Gap 4: Load Testing
**Status:** No baseline performance data  
**Mitigation:** Load test in Sprint 6  
**Future:** Continuous performance testing

---

## Success Metrics

| Metric | Current | Target | Sprint |
|--------|---------|--------|--------|
| **CVE Count** | 8 (4 high, 4 moderate) | 0 | Sprint 1 |
| **HTTPS Enabled** | No | Yes | Sprint 1 |
| **Secrets in Code** | 0 | 0 | Sprint 1 |
| **Backend Test Coverage** | 60% | 85%+ | Sprint 3 |
| **Frontend Test Coverage** | 0% | 85%+ | Sprint 6 |
| **Monitoring Enabled** | No | Yes | Sprint 2 |
| **Database Backups** | No | Daily | Sprint 4 |
| **P95 Response Time** | Unknown | < 500ms | Sprint 6 |

---

## Dependencies

### External Dependencies
- AWS Secrets Manager (or HashiCorp Vault)
- Let's Encrypt certificate authority
- Prometheus + Grafana + Loki (self-hosted or managed)

### Internal Dependencies
- PostgreSQL 15+ (already in use)
- Docker Compose (already in use)
- Maven + npm (already in use)

---

## Rollback Plan

### Sprint 1-2 (Additive Changes)
- Rollback: Revert Git commits
- Risk: Low (no breaking changes)

### Sprint 3-4 (Circuit Breakers)
- Rollback: Disable circuit breaker via config
- Risk: Medium (fallback behavior)

### Sprint 5-6 (Frontend Rewrite)
- Rollback: Feature flag to old components
- Risk: High (UI changes)

---

**Next:** See task-backlog.md for detailed task breakdown
