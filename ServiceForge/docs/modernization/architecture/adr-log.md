# ServiceForge ADR Log

**Version:** 1.0  
**Date:** 2026-12-10  
**Status:** Draft for Review  
**Traceability:** Based on E1 Reverse Engineering Findings

---

## ADR-001: Angular CVE Upgrade

**Status:** Draft  
**Date:** 2026-12-10  
**Traceability:** E1 Phase 1.4 Security Scan (8 CVEs in Angular 17.3.0)

### Context
E1 security scan identified 8 CVEs in Angular 17.3.0 (4 high severity, 4 moderate severity). Current frontend is vulnerable to known security issues. System is internal-only but security best practices require patching known vulnerabilities.

### Decision
Upgrade Angular from 17.3.0 to 17.3.12+ to remediate all 8 CVEs. Perform upgrade in single atomic commit with full regression testing.

### Consequences
**Positive:**
- Eliminates 8 known security vulnerabilities
- Aligns with security best practices
- Low risk (patch version upgrade)
- Estimated effort: 1 hour

**Negative:**
- Requires regression testing of all frontend features
- Potential for minor breaking changes in patch version

**Neutral:**
- No functional changes expected
- No API contract changes

### Alternatives Rejected

**Alternative 1: Defer upgrade until major version**
- **Rejected:** Leaves known vulnerabilities unpatched
- **Risk:** High severity CVEs remain exploitable

**Alternative 2: Selective patching of individual packages**
- **Rejected:** Complex dependency resolution, higher risk
- **Risk:** May not fully remediate all CVEs

### Implementation
```bash
cd frontend
npm update @angular/core @angular/common @angular/router @angular/forms
npm audit  # Verify 0 vulnerabilities
npm test   # Run full test suite
```

---

## ADR-002: HTTPS Enforcement

**Status:** Draft  
**Date:** 2026-12-10  
**Traceability:** E1 Phase 5.3 Compliance Map (OWASP A02:2021 Cryptographic Failures)

### Context
Current deployment uses HTTP-only communication. E1 compliance analysis shows vulnerability to man-in-the-middle attacks and eavesdropping. While system is internal-only, HTTPS is security best practice and required for OWASP compliance.

### Decision
Deploy nginx reverse proxy with Let's Encrypt TLS certificate. Enforce HTTPS-only with HSTS header. Redirect all HTTP traffic to HTTPS.

### Consequences
**Positive:**
- Protects data in transit (customer names, technician names)
- Meets OWASP Top 10 cryptographic requirements
- Industry standard security practice
- Free certificate via Let's Encrypt

**Negative:**
- Adds nginx as infrastructure dependency
- Certificate renewal automation required (90-day expiry)
- Estimated effort: 2-4 hours

**Neutral:**
- No application code changes required
- Transparent to end users

### Alternatives Rejected

**Alternative 1: Spring Boot embedded TLS**
- **Rejected:** Less flexible than nginx, harder to manage certificates
- **Reason:** nginx is industry standard for TLS termination

**Alternative 2: Defer HTTPS (internal-only argument)**
- **Rejected:** Security best practice regardless of deployment model
- **Risk:** Credentials/data exposed if network compromised

### Implementation
```nginx
server {
  listen 443 ssl http2;
  server_name serviceforge.internal;
  
  ssl_certificate /etc/letsencrypt/live/serviceforge.internal/fullchain.pem;
  ssl_certificate_key /etc/letsencrypt/live/serviceforge.internal/privkey.pem;
  ssl_protocols TLSv1.2 TLSv1.3;
  
  add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
  
  location / {
    proxy_pass http://localhost:8080;
    proxy_set_header X-Forwarded-Proto https;
  }
}
```

---

## ADR-003: Secrets Management

**Status:** Draft  
**Date:** 2026-12-10  
**Traceability:** E1 Phase 1.4 Security Scan (hardcoded credentials in docker-compose.yml)

### Context
Database credentials currently hardcoded in docker-compose.yml (dev_password_123). E1 security scan flagged this as CWE-798 (Hardcoded Credentials). While acceptable for local development, production deployment requires secure secrets management.

### Decision
Use AWS Secrets Manager for production secrets. Environment variables for local development. Spring Boot externalized configuration to inject secrets at runtime.

### Consequences
**Positive:**
- Eliminates hardcoded credentials
- Centralized secrets management
- Audit trail for secret access
- Automatic secret rotation support

**Negative:**
- AWS dependency (vendor lock-in)
- Additional infrastructure cost (~$0.40/secret/month)
- Estimated effort: 2-4 hours

**Neutral:**
- Requires AWS account setup
- Local development uses .env file (not committed)

### Alternatives Rejected

**Alternative 1: HashiCorp Vault**
- **Rejected:** Higher operational complexity, self-hosted
- **Reason:** AWS Secrets Manager is simpler for small team

**Alternative 2: Kubernetes Secrets**
- **Rejected:** Assumes Kubernetes deployment (not decided yet)
- **Reason:** AWS Secrets Manager is deployment-agnostic

**Alternative 3: Keep hardcoded (internal-only argument)**
- **Rejected:** Security best practice violation
- **Risk:** Credentials exposed in version control history

### Implementation
```yaml
# application-prod.properties
spring.datasource.password=${DB_PASSWORD}  # From AWS Secrets Manager

# Retrieve secret at startup
aws secretsmanager get-secret-value --secret-id serviceforge/db/password --query SecretString --output text
```

---

## ADR-004: Security Headers

**Status:** Draft  
**Date:** 2026-12-10  
**Traceability:** E1 Phase 5.3 Compliance Map (OWASP A05:2021 Security Misconfiguration)

### Context
E1 compliance analysis shows missing security headers (HSTS, CSP, X-Frame-Options). These headers protect against clickjacking, XSS, and protocol downgrade attacks. Required for OWASP Top 10 compliance.

### Decision
Add Spring Security dependency (minimal configuration, no authentication). Configure security headers via SecurityFilterChain bean. Enable HSTS, CSP, X-Frame-Options, X-Content-Type-Options.

### Consequences
**Positive:**
- Protects against clickjacking (X-Frame-Options: DENY)
- Protects against XSS (Content-Security-Policy)
- Enforces HTTPS (Strict-Transport-Security)
- OWASP compliance improvement

**Negative:**
- Adds Spring Security dependency (increases JAR size by ~2MB)
- Potential CSP conflicts with inline scripts (requires testing)
- Estimated effort: 1-2 hours

**Neutral:**
- No authentication/authorization logic added
- Headers only, no functional changes

### Alternatives Rejected

**Alternative 1: nginx-only headers**
- **Rejected:** Requires nginx for all deployments (limits flexibility)
- **Reason:** Application-level headers are deployment-agnostic

**Alternative 2: Custom servlet filter**
- **Rejected:** Reinventing the wheel, Spring Security is standard
- **Reason:** Spring Security provides tested implementation

### Implementation
```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
      .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())  // No auth
      .headers(headers -> headers
        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'"))
        .frameOptions(frame -> frame.deny())
        .httpStrictTransportSecurity(hsts -> hsts.maxAgeInSeconds(31536000))
        .xssProtection(xss -> xss.headerValue(XXssProtectionHeaderWriter.HeaderValue.ENABLED_MODE_BLOCK))
      )
      .csrf(csrf -> csrf.disable());  // Stateless API
    return http.build();
  }
}
```

---

## ADR-005: Circuit Breaker Pattern

**Status:** Draft  
**Date:** 2026-12-10  
**Traceability:** E1 Phase 5.2 NFR Baseline (no fault tolerance for OpenAI API)

### Context
Chat feature depends on OpenAI API (external service). E1 analysis shows no fault tolerance - if OpenAI is unavailable, chat feature fails completely. Need graceful degradation to maintain system availability.

### Decision
Implement circuit breaker pattern using Resilience4j. Configure 50% failure threshold, 60-second wait duration, fallback to error message. Apply to OpenAI API calls only (not MCP or database).

### Consequences
**Positive:**
- Prevents cascading failures
- Graceful degradation (chat unavailable message)
- Automatic recovery when OpenAI recovers
- Industry standard pattern (Netflix Hystrix successor)

**Negative:**
- Adds Resilience4j dependency
- Requires tuning of thresholds (failure rate, wait duration)
- Estimated effort: 2-4 hours

**Neutral:**
- No changes to happy path behavior
- Fallback message visible to users during outages

### Alternatives Rejected

**Alternative 1: Retry logic only**
- **Rejected:** Doesn't prevent cascading failures, increases latency
- **Reason:** Circuit breaker is more robust

**Alternative 2: Manual failover**
- **Rejected:** Requires human intervention, slow recovery
- **Reason:** Automatic recovery is better user experience

**Alternative 3: No fault tolerance (fail fast)**
- **Rejected:** Poor user experience, violates reliability requirements
- **Reason:** Graceful degradation is expected for production systems

### Implementation
```java
@Service
public class ChatOrchestrator {
  @CircuitBreaker(name = "openai", fallbackMethod = "fallbackChatResponse")
  public ChatResponse chat(ChatRequest request) {
    return openAiClient.complete(request);  // May throw exception
  }
  
  private ChatResponse fallbackChatResponse(ChatRequest request, Exception e) {
    log.warn("OpenAI circuit breaker open, returning fallback", e);
    return new ChatResponse(
      "Chat service is temporarily unavailable. Please try again in a few minutes.",
      null, null
    );
  }
}

# application.yml
resilience4j.circuitbreaker:
  instances:
    openai:
      failureRateThreshold: 50
      waitDurationInOpenState: 60s
      slidingWindowSize: 10
```

---

## ADR-006: Monitoring Stack Selection

**Status:** Draft  
**Date:** 2026-12-10  
**Traceability:** E1 Phase 5.2 NFR Baseline (no monitoring or observability)

### Context
E1 analysis shows zero monitoring/observability. No metrics, no dashboards, no alerting. Cannot detect outages, performance degradation, or capacity issues. Production deployment requires observability.

### Decision
Deploy Prometheus (metrics collection) + Grafana (dashboards) + Loki (log aggregation). Use Spring Boot Actuator for metrics exposure. Deploy as Docker Compose stack alongside application.

### Consequences
**Positive:**
- Industry standard open-source stack
- Rich ecosystem (exporters, dashboards, alerts)
- No vendor lock-in
- Free (self-hosted)

**Negative:**
- Operational overhead (3 additional services to manage)
- Storage requirements (~10GB/month for metrics + logs)
- Estimated effort: 8-12 hours

**Neutral:**
- Requires infrastructure for hosting
- Learning curve for team

### Alternatives Rejected

**Alternative 1: Cloud-native monitoring (CloudWatch, Datadog)**
- **Rejected:** Higher cost, vendor lock-in
- **Reason:** Prometheus/Grafana is sufficient for internal system

**Alternative 2: ELK Stack (Elasticsearch, Logstash, Kibana)**
- **Rejected:** Higher resource requirements, more complex
- **Reason:** Loki is lighter weight, designed for logs

**Alternative 3: No monitoring (defer to later)**
- **Rejected:** Production deployment without monitoring is unacceptable
- **Risk:** Cannot detect or diagnose production issues

### Implementation
```yaml
# docker-compose.monitoring.yml
services:
  prometheus:
    image: prom/prometheus:latest
    ports: ["9090:9090"]
    volumes:
      - ./prometheus.yml:/etc/prometheus/prometheus.yml
  
  grafana:
    image: grafana/grafana:latest
    ports: ["3000:3000"]
    environment:
      - GF_SECURITY_ADMIN_PASSWORD=${GRAFANA_PASSWORD}
  
  loki:
    image: grafana/loki:latest
    ports: ["3100:3100"]
```

---

## ADR-007: CI/CD Pipeline Design

**Status:** Draft  
**Date:** 2026-12-10  
**Traceability:** E1 Phase 5.2 NFR Baseline (no CI/CD pipeline)

### Context
E1 analysis shows manual build/test/deploy process. No automated testing on commits, no deployment automation. High risk of human error, slow feedback loop. Production deployment requires CI/CD.

### Decision
Implement GitHub Actions pipeline with 3 stages: Build → Test → Deploy. Run on every commit to main branch. Deploy to staging automatically, production manually (approval gate).

### Consequences
**Positive:**
- Automated testing on every commit
- Fast feedback loop (< 10 minutes)
- Consistent build/test/deploy process
- Free for public repositories

**Negative:**
- GitHub Actions dependency (vendor lock-in)
- Requires GitHub repository (already using Git)
- Estimated effort: 4-6 hours

**Neutral:**
- Requires secrets configuration (GitHub Secrets)
- Learning curve for GitHub Actions syntax

### Alternatives Rejected

**Alternative 1: Jenkins**
- **Rejected:** Self-hosted, higher operational overhead
- **Reason:** GitHub Actions is simpler for small team

**Alternative 2: GitLab CI**
- **Rejected:** Requires GitLab migration (currently using GitHub)
- **Reason:** GitHub Actions integrates with existing repository

**Alternative 3: Manual deployment (status quo)**
- **Rejected:** High risk of human error, slow feedback
- **Risk:** Production bugs not caught by automated tests

### Implementation
```yaml
# .github/workflows/ci.yml
name: CI/CD Pipeline
on:
  push:
    branches: [main]
  pull_request:
    branches: [main]

jobs:
  backend-test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with: {java-version: '17'}
      - run: cd backend && mvn verify
  
  frontend-test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-node@v3
        with: {node-version: '18'}
      - run: cd frontend && npm ci && npm test
  
  deploy-staging:
    needs: [backend-test, frontend-test]
    if: github.ref == 'refs/heads/main'
    runs-on: ubuntu-latest
    steps:
      - run: echo "Deploy to staging"
```

---

## ADR-008: Database Backup Strategy

**Status:** Draft  
**Date:** 2026-12-10  
**Traceability:** E1 Phase 5.2 NFR Baseline (no database backups)

### Context
E1 analysis shows no database backup strategy. Data loss risk is unacceptable for production system. Need automated backups with point-in-time recovery capability.

### Decision
Implement daily full backups (pg_dump) + continuous WAL archiving for point-in-time recovery. Retain 30 daily backups, 12 monthly backups. Store backups in S3 with encryption.

### Consequences
**Positive:**
- Protects against data loss (hardware failure, human error)
- Point-in-time recovery (RPO < 1 hour)
- Automated backup process
- S3 durability (99.999999999%)

**Negative:**
- Storage cost (~$5/month for 100GB backups)
- Restore time ~1 hour for full backup (RTO)
- Estimated effort: 2-4 hours

**Neutral:**
- Requires S3 bucket setup
- Requires backup monitoring/alerting

### Alternatives Rejected

**Alternative 1: PostgreSQL replication only**
- **Rejected:** Doesn't protect against logical errors (DELETE without WHERE)
- **Reason:** Backups are complementary to replication

**Alternative 2: Snapshot-based backups (EBS snapshots)**
- **Rejected:** Requires AWS RDS or EC2, not deployment-agnostic
- **Reason:** pg_dump works with any PostgreSQL deployment

**Alternative 3: No backups (rely on PostgreSQL durability)**
- **Rejected:** Unacceptable data loss risk
- **Risk:** Hardware failure, human error, ransomware

### Implementation
```bash
# Daily backup script (cron: 0 2 * * *)
#!/bin/bash
BACKUP_FILE="backup_$(date +%Y%m%d_%H%M%S).dump"
pg_dump -h localhost -U serviceforge_user -d serviceforge -F c -f /tmp/$BACKUP_FILE
aws s3 cp /tmp/$BACKUP_FILE s3://serviceforge-backups/daily/ --sse AES256
rm /tmp/$BACKUP_FILE

# WAL archiving (postgresql.conf)
archive_mode = on
archive_command = 'aws s3 cp %p s3://serviceforge-backups/wal/%f --sse AES256'
```

---

## Summary

| ADR | Priority | Effort | Dependencies | Status |
|-----|----------|--------|--------------|--------|
| ADR-001 | P0 | 1h | None | Draft |
| ADR-002 | P0 | 2-4h | None | Draft |
| ADR-003 | P0 | 2-4h | AWS account | Draft |
| ADR-004 | P1 | 1-2h | ADR-001 | Draft |
| ADR-005 | P1 | 2-4h | ADR-001 | Draft |
| ADR-006 | P1 | 8-12h | Docker | Draft |
| ADR-007 | P1 | 4-6h | GitHub | Draft |
| ADR-008 | P1 | 2-4h | AWS account | Draft |

**Total Effort:** 22-37 hours (3-5 days)

---

**Document Status:** Draft for Review  
**Last Updated:** 2026-12-10  
**Version:** 1.0
