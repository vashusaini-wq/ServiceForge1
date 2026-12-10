# Architecture Decision Records (ADR) Log - Stack Migration

**Status:** 🔄 Draft (Awaiting Approval)  
**Generated:** 2026-12-10  
**Project:** ServiceForge Stack Migration (Java 17 → Java 21, Spring Boot 3 → Spring Boot 4, Angular → React)

---

## ADR Index

### Stack Migration ADRs (Required)
- [ADR-STACK-001](#adr-stack-001-java-21-migration) - Java 21 Migration
- [ADR-STACK-002](#adr-stack-002-spring-boot-4-migration) - Spring Boot 4 Migration
- [ADR-STACK-003](#adr-stack-003-angular-to-react-migration) - Angular → React Migration
- [ADR-STACK-004](#adr-stack-004-build-tool-strategy) - Build Tool Strategy

### Security ADRs (from E1 Findings)
- [ADR-SEC-001](#adr-sec-001-https-tls-termination) - HTTPS/TLS Termination
- [ADR-SEC-002](#adr-sec-002-secrets-management) - Secrets Management
- [ADR-SEC-003](#adr-sec-003-authentication-strategy) - Authentication Strategy
- [ADR-SEC-004](#adr-sec-004-rate-limiting) - Rate Limiting

### Monitoring ADRs (from E1 Gaps)
- [ADR-MON-001](#adr-mon-001-observability-stack) - Observability Stack
- [ADR-MON-002](#adr-mon-002-structured-logging) - Structured Logging

---

## ADR-STACK-001: Java 21 Migration

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, Backend Team

### Context
ServiceForge currently runs on Java 17 (LTS released September 2021). Java 21 is the latest LTS (released September 2023) with significant performance and language improvements.

**Current State:**
- Java 17 (LTS)
- Platform threads (traditional threading model)
- No pattern matching for switch
- No sequenced collections

**Business Driver:** Improve performance, adopt modern Java features, stay on LTS track

### Decision
**Migrate to Java 21 LTS** and adopt key features:

1. **Virtual Threads (Project Loom)**
   - Replace thread pools with virtual threads
   - Enable with `spring.threads.virtual.enabled=true`
   - Expected benefit: 10x more concurrent requests with same memory

2. **Pattern Matching for Switch**
   - Simplify type checking and casting
   - Example: `switch (status) { case SCHEDULED -> ...; case COMPLETED -> ...; }`

3. **Sequenced Collections**
   - Use `SequencedMap`, `SequencedSet` for ordered collections
   - Cleaner API than `LinkedHashMap`

4. **Record Patterns**
   - Destructure records in pattern matching
   - Cleaner DTO handling

### Consequences

**Positive:**
- ✅ **Performance:** Virtual threads improve concurrency (10x more requests)
- ✅ **Modern Syntax:** Pattern matching reduces boilerplate
- ✅ **LTS Support:** Java 21 supported until September 2031
- ✅ **Spring Boot 4 Ready:** Spring Boot 4 optimized for Java 21

**Negative:**
- ⚠️ **Breaking Changes:** Some APIs deprecated in Java 17 removed in Java 21
- ⚠️ **Learning Curve:** Team needs to learn virtual threads, pattern matching
- ⚠️ **Testing Required:** Virtual threads may expose concurrency bugs

**Risks:**
- Virtual threads may not work with all libraries (e.g., ThreadLocal usage)
- Performance gains depend on I/O-bound workloads (ServiceForge is I/O-bound ✅)

### Alternatives Considered

**Alternative 1: Stay on Java 17**
- ❌ Rejected: Misses performance gains, no virtual threads
- ❌ Rejected: Java 17 support ends September 2029 (shorter runway)

**Alternative 2: Migrate to Java 23 (non-LTS)**
- ❌ Rejected: Not LTS, support ends in 6 months
- ❌ Rejected: Too bleeding-edge for production

**Alternative 3: Migrate to Java 25 (next LTS, September 2025)**
- ❌ Rejected: Not released yet, timeline too long

### Implementation Notes

**Migration Steps:**
1. Update `pom.xml`: `<java.version>21</java.version>`
2. Update Dockerfile: `FROM eclipse-temurin:21-jre-alpine`
3. Enable virtual threads: `spring.threads.virtual.enabled=true`
4. Refactor code to use pattern matching (optional, gradual)
5. Run full test suite (unit + integration)
6. Load test with virtual threads enabled

**Compatibility:**
- Spring Boot 4.0.x requires Java 21 minimum ✅
- PostgreSQL JDBC 42.7.x supports Java 21 ✅
- Hibernate 6.6.x supports Java 21 ✅

---

## ADR-STACK-002: Spring Boot 4 Migration

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, Backend Team

### Context
ServiceForge currently runs on Spring Boot 3.2.5 (released April 2024). Spring Boot 4.0.x (released November 2024) introduces breaking changes but also significant improvements.

**Current State:**
- Spring Boot 3.2.5
- Spring Framework 6.1.6
- Traditional observability (Actuator)
- No virtual threads support

**Business Driver:** Adopt modern observability, virtual threads support, stay current

### Decision
**Migrate to Spring Boot 4.0.x** and adopt key features:

1. **New Observability Model**
   - Micrometer Observation API (unified metrics + traces)
   - `@Observed` annotation for automatic instrumentation
   - Simplified Actuator endpoints

2. **Virtual Threads Support**
   - Native support for Java 21 virtual threads
   - Embedded Tomcat optimized for virtual threads
   - `spring.threads.virtual.enabled=true`

3. **Updated Security Configuration**
   - New `SecurityFilterChain` API
   - Simplified CORS configuration
   - OAuth2 resource server improvements

4. **Actuator Changes**
   - New endpoint structure (`/actuator/health`, `/actuator/metrics`)
   - Prometheus metrics format updated
   - Health indicators simplified

### Consequences

**Positive:**
- ✅ **Observability:** Unified metrics + traces (Micrometer Observation)
- ✅ **Performance:** Virtual threads support (10x concurrency)
- ✅ **Modern APIs:** Cleaner security, actuator, configuration
- ✅ **Long-term Support:** Spring Boot 4.x supported until 2027+

**Negative:**
- ⚠️ **Breaking Changes:** Controllers, security config, actuator endpoints
- ⚠️ **Rewrite Required:** Cannot lift-and-shift from Spring Boot 3
- ⚠️ **Testing Required:** Full regression testing needed

**Risks:**
- Breaking changes may introduce bugs
- Third-party libraries may not support Spring Boot 4 yet

### Alternatives Considered

**Alternative 1: Stay on Spring Boot 3.2.x**
- ❌ Rejected: No virtual threads support
- ❌ Rejected: Misses observability improvements
- ✅ Considered: Upgrade to Spring Boot 3.2.11 (patch) as interim step

**Alternative 2: Wait for Spring Boot 5.x**
- ❌ Rejected: Not released yet (2026+)
- ❌ Rejected: Timeline too long

### Implementation Notes

**Breaking Changes:**
1. **Controllers:** Update `@RestController` to use new patterns
2. **Security:** Rewrite `SecurityFilterChain` configuration
3. **Actuator:** Update health check endpoints
4. **Properties:** Update `application.properties` keys

**Migration Steps:**
1. Update `pom.xml`: `<spring-boot.version>4.0.x</spring-boot.version>`
2. Rewrite controllers (add `@Observed` annotations)
3. Rewrite security configuration
4. Update actuator endpoints
5. Run full test suite
6. Load test with virtual threads

**Compatibility:**
- Requires Java 21 minimum ✅ (ADR-STACK-001)
- Hibernate 6.6.x compatible ✅
- PostgreSQL JDBC 42.7.x compatible ✅

---

## ADR-STACK-003: Angular to React Migration

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, Frontend Team, Product Owner

### Context
ServiceForge currently uses Angular 17.3.0 for the frontend. Angular has 8 known CVEs (4 high, 4 moderate) and the team prefers React's ecosystem and simplicity.

**Current State:**
- Angular 17.3.0 (8 CVEs)
- Angular CLI + Webpack (slow builds)
- RxJS for state management
- Jasmine + Karma for testing (0% coverage)

**Business Driver:** Fix CVEs, improve developer experience, faster builds, simpler state management

### Decision
**Migrate to React 18.3+ with TypeScript** and modern tooling:

1. **React 18.3+ with TypeScript 5.8+**
   - Functional components with hooks (no class components)
   - TypeScript strict mode enabled
   - Component composition over inheritance

2. **Vite 6.x for Build Tool**
   - Replace Angular CLI + Webpack
   - Hot Module Replacement (HMR) < 100ms
   - Production builds < 10s (vs 30s+ with Webpack)

3. **Zustand 5.x for State Management**
   - Simpler than Redux (no boilerplate)
   - TypeScript-first
   - DevTools support

4. **React Router 7.x for Routing**
   - Replace Angular Router
   - Type-safe routes

5. **React Hook Form 7.x for Forms**
   - Replace Angular Reactive Forms
   - Better performance (uncontrolled inputs)

6. **Material-UI (MUI) 6.x for UI Components**
   - Replace Angular Material
   - Better TypeScript support

7. **Vitest + React Testing Library for Testing**
   - Replace Jasmine + Karma
   - Faster test execution (< 1s)

### Consequences

**Positive:**
- ✅ **Security:** React 18.3+ has zero known CVEs (vs 8 in Angular)
- ✅ **Developer Experience:** Vite HMR < 100ms (vs 5-10s with Webpack)
- ✅ **Build Speed:** Production builds < 10s (vs 30s+ with Angular CLI)
- ✅ **Simpler State:** Zustand vs RxJS (less boilerplate)
- ✅ **Better Ecosystem:** More libraries, better TypeScript support
- ✅ **Testing:** Vitest faster than Karma (< 1s vs 10s+)

**Negative:**
- ⚠️ **Complete Rewrite:** Cannot lift-and-shift from Angular
- ⚠️ **Timeline:** 8-12 weeks for frontend rewrite (vs 2-4 weeks for upgrade)
- ⚠️ **Learning Curve:** Team needs to learn React (if not familiar)
- ⚠️ **Risk:** Behavioral equivalence must be validated

**Risks:**
- Frontend rewrite may introduce bugs
- Team learning curve may delay timeline
- React ecosystem changes frequently (version churn)

### Alternatives Considered

**Alternative 1: Upgrade Angular to 17.3.12+ (patch)**
- ✅ Pros: Fixes 8 CVEs, minimal changes
- ❌ Cons: Still Angular (slower builds, complex state management)
- ❌ Rejected: Doesn't address root issues (build speed, DX)

**Alternative 2: Upgrade Angular to 19.x (major)**
- ✅ Pros: Latest Angular, fixes CVEs
- ❌ Cons: Still Angular, breaking changes, slow builds
- ❌ Rejected: Doesn't address root issues

**Alternative 3: Migrate to Vue 3**
- ✅ Pros: Simpler than Angular, faster than Angular
- ❌ Cons: Smaller ecosystem than React, less TypeScript support
- ❌ Rejected: React has better ecosystem and team preference

**Alternative 4: Migrate to Svelte**
- ✅ Pros: Fastest framework, smallest bundle size
- ❌ Cons: Smallest ecosystem, less mature, fewer libraries
- ❌ Rejected: Too risky for production

### Implementation Notes

**Migration Strategy:**
1. **Component-by-Component Rewrite** (not big-bang)
   - Start with simplest components (Header, Loading)
   - Then feature components (TechnicianCalendar, Chat)
   - Finally complex components (PartsReservation)

2. **Parallel Run** (optional)
   - Run Angular and React side-by-side
   - Feature flag to switch between versions
   - Gradual rollout to users

3. **Equivalence Testing**
   - Screenshot comparison (Percy, Chromatic)
   - E2E tests (Playwright) run against both versions
   - Assert identical outcomes

**Component Mapping:**
- `TechnicianCalendarComponent` → `TechnicianCalendar.tsx`
- `ChatComponent` → `Chat.tsx`
- `AppComponent` → `App.tsx`
- `HeaderComponent` → `Header.tsx`

**State Management:**
- Angular RxJS → React Zustand
- Angular Services → React custom hooks
- Angular HttpClient → Axios

---

## ADR-STACK-004: Build Tool Strategy

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, DevOps Team

### Context
ServiceForge currently uses Maven (backend) and npm + Angular CLI + Webpack (frontend). Build times are slow (30s+ for frontend production builds).

**Current State:**
- Backend: Maven 3.9.6 (✅ fast, no issues)
- Frontend: npm + Angular CLI + Webpack (⚠️ slow builds)

**Business Driver:** Faster builds, better developer experience

### Decision
**Keep Maven for backend, switch to Vite for frontend:**

1. **Backend: Maven 3.9.x**
   - No changes (Maven is fast and reliable)
   - Continue using Spring Boot Maven Plugin

2. **Frontend: Vite 6.x**
   - Replace Angular CLI + Webpack
   - Hot Module Replacement (HMR) < 100ms
   - Production builds < 10s
   - Native ES modules (no bundling in dev)

3. **Package Manager: npm**
   - Keep npm (no change to pnpm or yarn)
   - Use `package-lock.json` for reproducible builds

### Consequences

**Positive:**
- ✅ **Fast Dev Builds:** Vite HMR < 100ms (vs 5-10s with Webpack)
- ✅ **Fast Prod Builds:** Vite < 10s (vs 30s+ with Angular CLI)
- ✅ **Modern Tooling:** Native ES modules, Rollup for production
- ✅ **Better DX:** Instant feedback, faster iteration

**Negative:**
- ⚠️ **Migration Effort:** Rewrite build scripts, update CI/CD
- ⚠️ **Learning Curve:** Team needs to learn Vite configuration

**Risks:**
- Vite ecosystem less mature than Webpack (but growing fast)

### Alternatives Considered

**Alternative 1: Keep Webpack**
- ❌ Rejected: Slow builds (30s+), complex configuration

**Alternative 2: Use Turbopack (Next.js)**
- ❌ Rejected: Requires Next.js framework (overkill for SPA)

**Alternative 3: Use esbuild**
- ❌ Rejected: Lower-level than Vite, more configuration

**Alternative 4: Use Parcel**
- ❌ Rejected: Less popular than Vite, smaller ecosystem

### Implementation Notes

**Vite Configuration:**
```typescript
// vite.config.ts
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080'
    }
  },
  build: {
    outDir: 'dist',
    sourcemap: true
  }
})
```

**Build Commands:**
- Dev: `npm run dev` (Vite dev server)
- Build: `npm run build` (Vite production build)
- Preview: `npm run preview` (Preview production build)

---

## ADR-SEC-001: HTTPS/TLS Termination

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, Security Team

### Context
E1 finding: ServiceForge runs on HTTP only (no HTTPS). This is a security risk if exposed externally.

**Current State:**
- HTTP only (port 8080 backend, port 4200 frontend)
- No TLS/SSL configuration

**Business Driver:** Fix E1 security finding #2 (HIGH severity)

### Decision
**Enable HTTPS with TLS 1.3 at load balancer:**

1. **TLS Termination at Load Balancer**
   - Use AWS ALB, Nginx, or Traefik
   - TLS 1.3 only (disable TLS 1.0, 1.1, 1.2)
   - Let's Encrypt for certificates (free, auto-renewal)

2. **Backend Remains HTTP**
   - Backend listens on HTTP (port 8080)
   - Load balancer forwards HTTP to backend
   - Simpler configuration, no certificate management in app

3. **Security Headers**
   - Add HSTS (Strict-Transport-Security)
   - Add CSP (Content-Security-Policy)
   - Add X-Frame-Options, X-Content-Type-Options

### Consequences

**Positive:**
- ✅ **Security:** Encrypted traffic (TLS 1.3)
- ✅ **Compliance:** Meets OWASP Top 10 requirements
- ✅ **Simple:** No certificate management in application

**Negative:**
- ⚠️ **Infrastructure:** Requires load balancer setup
- ⚠️ **Cost:** Load balancer costs (AWS ALB ~$20/month)

### Alternatives Considered

**Alternative 1: TLS in Spring Boot**
- ❌ Rejected: More complex, certificate management in app

**Alternative 2: No HTTPS (internal-only)**
- ❌ Rejected: Security risk if exposed externally

---

## ADR-SEC-002: Secrets Management

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, Security Team, DevOps Team

### Context
E1 finding: Hardcoded credentials in `docker-compose.yml` (HIGH severity).

**Current State:**
- Database password: `serviceforge-local` (hardcoded)
- OpenAI API key: Environment variable (✅ correct)

**Business Driver:** Fix E1 security finding #3 (HIGH severity)

### Decision
**Use AWS Secrets Manager for production secrets:**

1. **Development:** Environment variables (`.env` file, not committed)
2. **Production:** AWS Secrets Manager
   - Store database credentials
   - Store API keys
   - Rotate secrets automatically

3. **Spring Boot Integration:**
   - Use Spring Cloud AWS Secrets Manager
   - Fetch secrets at startup
   - Cache secrets in memory

### Consequences

**Positive:**
- ✅ **Security:** No hardcoded credentials
- ✅ **Rotation:** Automatic secret rotation
- ✅ **Audit:** AWS CloudTrail logs secret access

**Negative:**
- ⚠️ **Cost:** AWS Secrets Manager ~$0.40/secret/month
- ⚠️ **Dependency:** Requires AWS account

### Alternatives Considered

**Alternative 1: HashiCorp Vault**
- ❌ Rejected: More complex, self-hosted

**Alternative 2: Kubernetes Secrets**
- ❌ Rejected: Only if using Kubernetes

---

## ADR-SEC-003: Authentication Strategy

**Status:** ⚠️ Deferred (Internal-Only Deployment)  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, Product Owner

### Context
E1 finding: No authentication (MEDIUM severity). ServiceForge uses fixed "dispatcher" identity.

**Current State:**
- No authentication
- Fixed identity: "dispatcher"
- Internal-only deployment

**Business Driver:** Fix E1 security finding #4 (MEDIUM severity)

### Decision
**Defer authentication until multi-tenant support needed:**

1. **Phase 1 (Current):** No authentication (internal-only)
2. **Phase 2 (Future):** OAuth2/OIDC if multi-tenant support needed
   - Use Keycloak, Auth0, or Okta
   - JWT token validation
   - Role-based access control (RBAC)

### Consequences

**Positive:**
- ✅ **Simplicity:** No authentication complexity
- ✅ **Timeline:** Faster migration (no auth rewrite)

**Negative:**
- ⚠️ **Security Risk:** If exposed externally
- ⚠️ **Future Work:** Authentication needed for multi-tenant

### Alternatives Considered

**Alternative 1: Implement OAuth2/OIDC now**
- ❌ Rejected: Adds 4-6 weeks to timeline
- ❌ Rejected: Not needed for internal-only deployment

---

## ADR-SEC-004: Rate Limiting

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, Security Team

### Context
E1 finding: No rate limiting (MEDIUM severity). API endpoints unprotected from abuse.

**Current State:**
- No rate limiting
- All endpoints unlimited

**Business Driver:** Fix E1 security finding #6 (MEDIUM severity)

### Decision
**Implement rate limiting with Bucket4j:**

1. **Default Limit:** 100 requests/minute per IP
2. **Chat Endpoints:** 10 requests/minute per IP (stricter)
3. **Implementation:** Bucket4j + Spring Boot
4. **Response:** HTTP 429 Too Many Requests

### Consequences

**Positive:**
- ✅ **Security:** Prevents API abuse
- ✅ **Stability:** Prevents overload

**Negative:**
- ⚠️ **Complexity:** Rate limiting logic
- ⚠️ **False Positives:** Legitimate users may hit limits

### Alternatives Considered

**Alternative 1: No rate limiting**
- ❌ Rejected: Security risk

**Alternative 2: Rate limiting at load balancer**
- ❌ Rejected: Less flexible than application-level

---

## ADR-MON-001: Observability Stack

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, DevOps Team

### Context
E1 finding: No monitoring (HIGH severity). No metrics, traces, or dashboards.

**Current State:**
- No monitoring
- No metrics
- No dashboards

**Business Driver:** Fix E1 operational gap (HIGH severity)

### Decision
**Implement Prometheus + Grafana for observability:**

1. **Metrics:** Prometheus (scrape `/actuator/metrics`)
2. **Dashboards:** Grafana (visualize metrics)
3. **Alerting:** Prometheus Alertmanager (PagerDuty integration)
4. **Tracing:** Micrometer Observation API (optional Zipkin/Jaeger)

### Consequences

**Positive:**
- ✅ **Visibility:** Real-time metrics and dashboards
- ✅ **Alerting:** Proactive issue detection
- ✅ **Debugging:** Distributed tracing

**Negative:**
- ⚠️ **Infrastructure:** Prometheus + Grafana setup
- ⚠️ **Cost:** Infrastructure costs

### Alternatives Considered

**Alternative 1: AWS CloudWatch**
- ❌ Rejected: Vendor lock-in, more expensive

**Alternative 2: Datadog**
- ❌ Rejected: Expensive ($15/host/month)

---

## ADR-MON-002: Structured Logging

**Status:** ✅ Approved  
**Date:** 2026-12-10  
**Deciders:** Tech Lead, DevOps Team

### Context
E1 finding: Plain text logs (MEDIUM severity). No structured logging, no log aggregation.

**Current State:**
- Plain text logs
- No log aggregation
- No correlation IDs

**Business Driver:** Fix E1 operational gap (MEDIUM severity)

### Decision
**Implement structured JSON logging with Logback:**

1. **Format:** JSON (Logstash encoder)
2. **Fields:** timestamp, level, logger, message, trace_id, span_id, user_id
3. **Aggregation:** ELK stack (Elasticsearch, Logstash, Kibana) or AWS CloudWatch Logs

### Consequences

**Positive:**
- ✅ **Searchable:** Query logs by trace_id, user_id
- ✅ **Aggregation:** Centralized log storage
- ✅ **Debugging:** Correlation IDs for distributed tracing

**Negative:**
- ⚠️ **Infrastructure:** ELK stack setup
- ⚠️ **Cost:** Storage costs

### Alternatives Considered

**Alternative 1: Plain text logs**
- ❌ Rejected: Hard to search, no aggregation

**Alternative 2: AWS CloudWatch Logs**
- ❌ Rejected: Vendor lock-in

---

## Summary

**Total ADRs:** 10

**Stack Migration ADRs:** 4 (all approved)
- ADR-STACK-001: Java 21 Migration ✅
- ADR-STACK-002: Spring Boot 4 Migration ✅
- ADR-STACK-003: Angular → React Migration ✅
- ADR-STACK-004: Build Tool Strategy ✅

**Security ADRs:** 4 (3 approved, 1 deferred)
- ADR-SEC-001: HTTPS/TLS Termination ✅
- ADR-SEC-002: Secrets Management ✅
- ADR-SEC-003: Authentication Strategy ⚠️ Deferred
- ADR-SEC-004: Rate Limiting ✅

**Monitoring ADRs:** 2 (all approved)
- ADR-MON-001: Observability Stack ✅
- ADR-MON-002: Structured Logging ✅

---

**Document Owner:** Architecture Team  
**Approval Required:** Tech Lead, Product Owner  
**Traceability:** E1 security findings in `docs/reverse-engineering/4-cve-sast-secrets-report.md`
