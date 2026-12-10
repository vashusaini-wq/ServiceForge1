# ServiceForge Target Architecture

**Version:** 1.0  
**Date:** 2026-12-10  
**Status:** Draft for Review  
**Traceability:** Based on E1 Reverse Engineering (EXECUTIVE-SUMMARY.md)

---

## 1. Executive Overview

### 1.1 Target State Vision
ServiceForge will evolve from a well-architected internal prototype (70/100 health score) to a production-ready Field Service Management platform with:
- **Security Hardened:** Zero critical CVEs, HTTPS-only, secrets management
- **Observable:** Real-time monitoring, structured logging, alerting
- **Resilient:** Database backups, circuit breakers, graceful degradation
- **Maintainable:** CI/CD pipeline, API documentation, frontend test coverage

### 1.2 Key Improvements Over Current State
| Area | Current (E1) | Target | Improvement |
|------|--------------|--------|-------------|
| **Security** | 5/10 (8 CVEs, no HTTPS) | 9/10 | +80% |
| **Operations** | 4/10 (no monitoring) | 9/10 | +125% |
| **Test Coverage** | 60% (no frontend tests) | 85%+ | +42% |
| **Deployment** | Manual | Automated CI/CD | 100% |

### 1.3 Scope
**In Scope:** Security fixes, operational readiness, quality improvements  
**Out of Scope:** New features, authentication (internal-only), multi-tenancy

---

## 2. Scope & Constraints

### 2.1 Technology Stack (Locked)
| Layer | Technology | Version | Rationale |
|-------|------------|---------|-----------|
| **Backend** | Spring Boot | 3.2.5+ | Current stack, stable |
| **Language** | Java | 17 | LTS version |
| **Frontend** | Angular | 17.3.12+ | Security upgrade required |
| **Database** | PostgreSQL | 15+ | Current stack |
| **MCP** | Node.js + TypeScript | 18+/5.8+ | Current stack |
| **Build** | Maven + npm | Latest | Current tooling |

### 2.2 Architectural Constraints
- **Layered Architecture:** Maintain Controller → Service → Repository → Entity pattern
- **Stateless Backend:** No session state (horizontal scalability)
- **Internal-Only:** No authentication/authorization required
- **Monorepo:** Keep backend/frontend/mcp-server in single repository

### 2.3 Non-Functional Constraints
- **Response Time:** P95 < 500ms, P99 < 1000ms (NEEDS-EVIDENCE: baseline required)
- **Uptime:** 99.5% (43.8 hours downtime/year acceptable for internal system)
- **Concurrent Users:** Support 50 concurrent dispatchers (NEEDS-EVIDENCE: validate with load tests)
- **Data Retention:** 2 years active, 5 years archived (NEEDS-EVIDENCE: confirm with business)

---

## 3. Architecture Principles

### 3.1 Layering Principles
1. **Separation of Concerns:** Controllers handle HTTP, Services handle business logic, Repositories handle data
2. **Dependency Direction:** Outer layers depend on inner layers (Controller → Service → Repository)
3. **No Layer Skipping:** Controllers must not call Repositories directly
4. **DTO Boundaries:** DTOs at API boundary, Entities internal to service layer

### 3.2 Security Principles
1. **Defense in Depth:** Multiple security layers (HTTPS, input validation, SQL injection protection)
2. **Least Privilege:** Database user has minimal required permissions
3. **Secrets External:** No credentials in code or config files
4. **Fail Secure:** Errors do not expose sensitive information

### 3.3 Versioning Principles
1. **API Versioning:** Not required (internal-only, coordinated deployments)
2. **Database Versioning:** Flyway migrations with rollback scripts
3. **Semantic Versioning:** Backend/frontend follow semver for releases

---

## 4. Target Containers

### 4.1 Backend Service (Spring Boot API)
**Name:** serviceforge-backend  
**Technology:** Java 17, Spring Boot 3.2.5+, PostgreSQL driver  
**Port:** 8080  
**Data:** Manages technicians, jobs, parts, reservations, chat_pending_reservations tables

**Build Commands:**
```bash
cd backend
mvn clean package -DskipTests
# Output: target/serviceforge-backend-1.0.0.jar
```

**Test Commands:**
```bash
cd backend
mvn test                           # Unit tests only
mvn verify -Dtest.postgres=true    # Integration tests with PostgreSQL
mvn verify -Pcoverage              # Generate JaCoCo coverage report
# Coverage report: target/site/jacoco/index.html
```

**Lint Commands:**
```bash
cd backend
mvn checkstyle:check               # Code style validation
mvn spotbugs:check                 # Static analysis
```

**Health Check:** `GET /actuator/health` (Spring Boot Actuator)

---

### 4.2 Frontend Service (Angular SPA)
**Name:** serviceforge-frontend  
**Technology:** Angular 17.3.12+, TypeScript 5.4+  
**Port:** 4200 (dev), 80/443 (prod via nginx)  
**Data:** None (stateless UI)

**Build Commands:**
```bash
cd frontend
npm ci                             # Clean install dependencies
npm run build                      # Development build
npm run build:prod                 # Production build (AOT, minified)
# Output: dist/serviceforge-frontend/
```

**Test Commands:**
```bash
cd frontend
npm test                           # Jasmine/Karma unit tests
npm run test:coverage              # Generate coverage report
# Coverage report: coverage/index.html
npm run e2e                        # Playwright E2E tests (NEEDS-IMPLEMENTATION)
```

**Lint Commands:**
```bash
cd frontend
npm run lint                       # ESLint + Angular linting
npm run lint:fix                   # Auto-fix linting issues
```

**Health Check:** Serve static files (no backend dependency)

---

### 4.3 MCP Server (AI Integration)
**Name:** serviceforge-mcp  
**Technology:** Node.js 18+, TypeScript 5.8+, MCP SDK 1.12.1  
**Port:** stdio (no network port)  
**Data:** None (proxies to backend API)

**Build Commands:**
```bash
cd mcp-server
npm ci                             # Clean install dependencies
npm run build                      # Compile TypeScript to JavaScript
# Output: dist/index.js
```

**Test Commands:**
```bash
cd mcp-server
npm test                           # Node.js test runner
npm run test:integration           # Integration tests with backend (NEEDS-IMPLEMENTATION)
```

**Lint Commands:**
```bash
cd mcp-server
npm run lint                       # ESLint + TypeScript linting
npm run lint:fix                   # Auto-fix linting issues
```

**Health Check:** MCP client connection test

---

### 4.4 Database (PostgreSQL)
**Name:** serviceforge-db  
**Technology:** PostgreSQL 15+  
**Port:** 5432  
**Data:** All persistent data (5 tables, ~1GB estimated after 1 year)

**Backup Commands:**
```bash
# Daily full backup
pg_dump -h localhost -U serviceforge_user -d serviceforge -F c -f backup_$(date +%Y%m%d).dump

# Continuous WAL archiving (NEEDS-CONFIGURATION)
# archive_mode = on
# archive_command = 'cp %p /backup/wal/%f'
```

**Restore Commands:**
```bash
# Restore from full backup
pg_restore -h localhost -U serviceforge_user -d serviceforge -c backup_20261210.dump

# Point-in-time recovery (NEEDS-CONFIGURATION)
```

**Health Check:** `SELECT 1` query via JDBC

---

## 5. Cross-Cutting Concerns

### 5.1 Authentication & Authorization
**Status:** Not implemented (internal-only deployment)  
**Identity:** Fixed "dispatcher" user for all operations  
**Risk Mitigation:** Network-level access control (VPN/firewall)

**Future Enhancement (if multi-tenant needed):**
- OAuth2/OIDC with Spring Security
- Role-based access control (DISPATCHER, ADMIN, TECHNICIAN)
- JWT token validation

---

### 5.2 Logging
**Current:** Plain text logs via Logback (Spring Boot default)  
**Target:** Structured JSON logging with correlation IDs

**Implementation:**
```xml
<!-- logback-spring.xml -->
<appender name="JSON" class="ch.qos.logback.core.ConsoleAppender">
  <encoder class="net.logstash.logback.encoder.LogstashEncoder">
    <includeMdcKeyName>correlationId</includeMdcKeyName>
    <includeMdcKeyName>userId</includeMdcKeyName>
  </encoder>
</appender>
```

**Log Levels:**
- **ERROR:** Application errors, exceptions
- **WARN:** Business rule violations, degraded performance
- **INFO:** Request/response, state changes
- **DEBUG:** Detailed troubleshooting (disabled in production)

**Retention:** 30 days (NEEDS-EVIDENCE: confirm with compliance)

---

### 5.3 Monitoring & Observability
**Target Stack:** Prometheus (metrics) + Grafana (dashboards) + Loki (logs)

**Metrics to Collect:**
- **Application:** Request rate, error rate, response time (P50/P95/P99)
- **JVM:** Heap usage, GC pauses, thread count
- **Database:** Connection pool usage, query execution time
- **Business:** Jobs booked/hour, parts reserved/hour, chat turns/hour

**Dashboards:**
1. **System Health:** Uptime, error rate, response time
2. **Business Metrics:** Jobs, reservations, chat usage
3. **Infrastructure:** CPU, memory, disk, network

**Alerting Rules:**
- Error rate > 5% for 5 minutes → PagerDuty alert
- P95 response time > 1000ms for 5 minutes → Slack alert
- Database connection pool > 80% for 5 minutes → Slack alert

---

### 5.4 Security Fixes (from E1 Findings)

#### 5.4.1 Angular CVE Remediation (P0)
**Finding:** 8 CVEs (4 high, 4 moderate) in Angular 17.3.0  
**Fix:** Upgrade to Angular 17.3.12+  
**Command:** `cd frontend && npm update @angular/core @angular/common`  
**Verification:** `npm audit` shows 0 vulnerabilities  
**Effort:** 1 hour  
**ADR:** ADR-001-angular-upgrade

#### 5.4.2 HTTPS Enforcement (P0)
**Finding:** HTTP-only communication (no TLS/SSL)  
**Fix:** Add nginx reverse proxy with Let's Encrypt certificate  
**Configuration:**
```nginx
server {
  listen 443 ssl http2;
  ssl_certificate /etc/letsencrypt/live/serviceforge.internal/fullchain.pem;
  ssl_certificate_key /etc/letsencrypt/live/serviceforge.internal/privkey.pem;
  location / {
    proxy_pass http://localhost:8080;
  }
}
```
**Effort:** 2-4 hours  
**ADR:** ADR-002-https-enforcement

#### 5.4.3 Secrets Management (P0)
**Finding:** Database credentials hardcoded in docker-compose.yml  
**Fix:** Use environment variables + AWS Secrets Manager (or HashiCorp Vault)  
**Implementation:**
```yaml
# docker-compose.yml
environment:
  SPRING_DATASOURCE_PASSWORD: ${DB_PASSWORD}  # From secrets manager
```
**Effort:** 2-4 hours  
**ADR:** ADR-003-secrets-management

#### 5.4.4 Security Headers (P1)
**Finding:** Missing security headers (HSTS, CSP, X-Frame-Options)  
**Fix:** Add Spring Security filter  
**Implementation:**
```java
@Bean
SecurityFilterChain securityFilterChain(HttpSecurity http) {
  http.headers()
    .contentSecurityPolicy("default-src 'self'")
    .and().frameOptions().deny()
    .and().httpStrictTransportSecurity().maxAgeInSeconds(31536000);
  return http.build();
}
```
**Effort:** 1-2 hours  
**ADR:** ADR-004-security-headers

---

### 5.5 Error Handling
**Current:** Global exception handler with ApiError DTO (✅ Good)  
**Target:** Add circuit breaker for external dependencies

**Circuit Breaker (Resilience4j):**
```java
@CircuitBreaker(name = "openai", fallbackMethod = "fallbackChatResponse")
public String callOpenAI(String prompt) {
  // OpenAI API call
}

public String fallbackChatResponse(String prompt, Exception e) {
  return "Chat service temporarily unavailable. Please try again.";
}
```
**Effort:** 2-4 hours  
**ADR:** ADR-005-circuit-breaker

---

## 6. NFR Budgets

### 6.1 Performance Budgets
| Metric | Target | Current | Evidence |
|--------|--------|---------|----------|
| **API Response Time (P95)** | < 500ms | NEEDS-EVIDENCE | No load tests |
| **API Response Time (P99)** | < 1000ms | NEEDS-EVIDENCE | No load tests |
| **Database Query Time (P95)** | < 100ms | NEEDS-EVIDENCE | No profiling |
| **Frontend Page Load** | < 2s | NEEDS-EVIDENCE | No Lighthouse audit |

**Validation:** Load test with JMeter (50 concurrent users, 1000 requests)

---

### 6.2 Scalability Budgets
| Metric | Target | Current | Evidence |
|--------|--------|---------|----------|
| **Concurrent Users** | 50 | NEEDS-EVIDENCE | No load tests |
| **Requests per Second** | 100 | NEEDS-EVIDENCE | No load tests |
| **Database Connections** | 20 | 10 (HikariCP default) | application.properties |
| **JVM Heap Size** | 2GB | Default (25% RAM) | No explicit config |

**Validation:** Load test with Gatling (ramp up to 100 RPS)

---

### 6.3 Reliability Budgets
| Metric | Target | Current | Evidence |
|--------|--------|---------|----------|
| **Uptime** | 99.5% | NEEDS-EVIDENCE | No monitoring |
| **Error Rate** | < 1% | NEEDS-EVIDENCE | No monitoring |
| **MTTR** | < 1 hour | NEEDS-EVIDENCE | No incident tracking |
| **Backup RPO** | 1 hour | NEEDS-EVIDENCE | No backups configured |
| **Backup RTO** | 4 hours | NEEDS-EVIDENCE | No restore tested |

**Validation:** Prometheus alerting + incident response runbook

---

### 6.4 Security Budgets
| Metric | Target | Current | Evidence |
|--------|--------|---------|----------|
| **CVE Count** | 0 critical, 0 high | 8 (4 high, 4 moderate) | npm audit (E1) |
| **OWASP Top 10 Compliance** | 80%+ | 30% | E1 compliance map |
| **CWE Top 25 Compliance** | 90%+ | 70% | E1 compliance map |
| **Secrets in Code** | 0 | 0 | Gitleaks scan (E1) |

**Validation:** Weekly dependency scans + quarterly penetration test

---

## 7. Compliance & Data

### 7.1 Applicable Compliance Frameworks
**GDPR:** ❌ Not applicable (no EU personal data)  
**HIPAA:** ❌ Not applicable (no health data)  
**PCI-DSS:** ❌ Not applicable (no payment data)  
**OWASP Top 10:** ✅ Applicable (web application security)  
**CWE Top 25:** ✅ Applicable (software security)

**Rationale:** Internal-only system with minimal PII (customer/technician names only)

---

### 7.2 Data Classification
| Data Type | Classification | Encryption at Rest | Encryption in Transit | Retention |
|-----------|----------------|--------------------|-----------------------|-----------|
| **Customer Names** | Internal | NEEDS-EVIDENCE | ✅ HTTPS (target) | 2 years |
| **Technician Names** | Internal | NEEDS-EVIDENCE | ✅ HTTPS (target) | 2 years |
| **Job Details** | Internal | NEEDS-EVIDENCE | ✅ HTTPS (target) | 2 years |
| **Part Inventory** | Internal | NEEDS-EVIDENCE | ✅ HTTPS (target) | 2 years |
| **Chat History** | Internal | NEEDS-EVIDENCE | ✅ HTTPS (target) | 90 days |

**Note:** No sensitive PII (SSN, DOB, payment info) stored

---

### 7.3 Data Residency
**Current:** Single PostgreSQL instance (location: NEEDS-EVIDENCE)  
**Target:** US-based data center (confirm with legal/compliance)  
**Backup Location:** Same region as primary database

---

### 7.4 Audit Requirements
**Access Logs:** Not required (internal-only, trusted users)  
**Change Logs:** Database audit trail for reservations (NEEDS-IMPLEMENTATION)  
**Compliance Audits:** Annual security review (NEEDS-EVIDENCE: schedule)

---

## 8. ADR References

| ADR | Title | Status | Traceability |
|-----|-------|--------|--------------|
| ADR-001 | Angular CVE Upgrade | Draft | E1 Security Findings |
| ADR-002 | HTTPS Enforcement | Draft | E1 Security Findings |
| ADR-003 | Secrets Management | Draft | E1 Security Findings |
| ADR-004 | Security Headers | Draft | E1 OWASP Compliance |
| ADR-005 | Circuit Breaker Pattern | Draft | E1 Reliability Gaps |
| ADR-006 | Monitoring Stack Selection | Draft | E1 Operations Gaps |
| ADR-007 | CI/CD Pipeline Design | Draft | E1 Operations Gaps |
| ADR-008 | Database Backup Strategy | Draft | E1 Reliability Gaps |

**Full ADRs:** See `docs/adr-log.md`

---

## 9. Traceability Matrix

### 9.1 Legacy → Target Mapping

| Legacy Component (E1) | Target Component | Change Type | Rationale |
|-----------------------|------------------|-------------|-----------|
| **Backend (Spring Boot 3.2.5)** | Backend (Spring Boot 3.2.5+) | Upgrade | Security patches |
| **Frontend (Angular 17.3.0)** | Frontend (Angular 17.3.12+) | Upgrade | Fix 8 CVEs |
| **PostgreSQL (Docker)** | PostgreSQL (Managed Service) | Migration | Production readiness |
| **No Monitoring** | Prometheus + Grafana | Addition | Observability |
| **No CI/CD** | GitHub Actions | Addition | Automation |
| **HTTP Only** | HTTPS (nginx + Let's Encrypt) | Addition | Security |
| **Hardcoded Secrets** | AWS Secrets Manager | Migration | Security |
| **Plain Text Logs** | JSON Logs (Logstash) | Enhancement | Structured logging |
| **No Backups** | pg_dump + WAL archiving | Addition | Disaster recovery |

### 9.2 Feature Continuity

| Feature (E1) | Status | Target State | Notes |
|--------------|--------|--------------|-------|
| **Feature 1: Technician Availability** | ✅ Complete | Maintain | No changes |
| **Feature 2: Parts Reservation** | ✅ Complete | Maintain | No changes |
| **Feature 3: Chat Interface** | ✅ Active | Maintain | Add circuit breaker |

**Guarantee:** All existing features remain functional after modernization

---

## Approval

**Prepared by:** Design Agent  
**Review Required:** Human approval before implementation  
**Next Steps:** Review ADRs, approve implementation plan, begin Phase 1 (P0 security fixes)

---

**Document Status:** Draft for Review  
**Last Updated:** 2026-12-10  
**Version:** 1.0
