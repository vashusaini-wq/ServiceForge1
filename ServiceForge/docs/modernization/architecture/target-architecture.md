# Target Architecture - ServiceForge Stack Migration

**Status:** 🔄 Draft (Awaiting Approval)  
**Generated:** 2026-12-10  
**Migration Type:** Full Stack Rewrite (Java 17 → Java 21, Spring Boot 3 → Spring Boot 4, Angular 17 → React 18+)

---

## 1. Executive Summary

**Migration Scope:** Complete stack migration with behavioral equivalence validation

**Current Stack (E1 Baseline):**
- Backend: Java 17 + Spring Boot 3.2.5
- Frontend: Angular 17.3.0
- Database: PostgreSQL 15
- Build: Maven 3.9.6 + npm 10.x

**Target Stack (E2 Goal):**
- Backend: Java 21 LTS + Spring Boot 4.0.x
- Frontend: React 18.3+ with TypeScript 5.8+
- Database: PostgreSQL 16+
- Build: Maven 3.9.x + Vite 6.x

**Migration Strategy:** Full rewrite with behavioral equivalence testing (0% lift-and-shift)

**Timeline:** 20-24 weeks (5-6 sprints)

**Risk Level:** HIGH (complete frontend rewrite + backend breaking changes)

---

## 2. Technology Stack

### 2.1 Backend Stack

| Component | Current (E1) | Target (E2) | Migration Path |
|-----------|--------------|-------------|----------------|
| **Language** | Java 17 | **Java 21 LTS** | Adopt virtual threads, pattern matching, sequenced collections |
| **Framework** | Spring Boot 3.2.5 | **Spring Boot 4.0.x** | Rewrite controllers, update security config, adopt new observability |
| **ORM** | Hibernate 6.4.4 | **Hibernate 6.6.x** | Update entity mappings, test lazy loading |
| **Database Driver** | PostgreSQL JDBC 42.7.3 | **PostgreSQL JDBC 42.7.x** | Minor version update |
| **Migration Tool** | Flyway 9.22.3 | **Flyway 10.x** | Update migration scripts syntax |
| **Validation** | Jakarta Bean Validation 3.0 | **Jakarta Bean Validation 3.1** | No changes expected |
| **Build Tool** | Maven 3.9.6 | **Maven 3.9.x** | No changes |

**Key Java 21 Features to Adopt:**
- Virtual threads (Project Loom) for improved concurrency
- Pattern matching for switch expressions
- Sequenced collections (SequencedMap, SequencedSet)
- Record patterns for cleaner DTOs

**Key Spring Boot 4 Changes:**
- New observability model (Micrometer Observation API)
- Virtual threads support in embedded Tomcat
- Updated security configuration (SecurityFilterChain changes)
- New actuator endpoints structure

---

### 2.2 Frontend Stack

| Component | Current (E1) | Target (E2) | Migration Path |
|-----------|--------------|-------------|----------------|
| **Framework** | Angular 17.3.0 | **React 18.3+** | Complete rewrite (component-by-component) |
| **Language** | TypeScript 5.4 | **TypeScript 5.8+** | Update tsconfig, adopt new features |
| **Build Tool** | Angular CLI + Webpack | **Vite 6.x** | Replace build pipeline, update scripts |
| **State Management** | RxJS + Services | **Zustand 5.x** | Rewrite state logic (simpler than Redux) |
| **Routing** | Angular Router | **React Router 7.x** | Rewrite route definitions |
| **Forms** | Angular Reactive Forms | **React Hook Form 7.x** | Rewrite form validation |
| **HTTP Client** | Angular HttpClient | **Axios 1.x** | Rewrite API calls |
| **UI Components** | Angular Material | **Material-UI (MUI) 6.x** | Rewrite component usage |
| **Testing** | Jasmine + Karma | **Vitest + React Testing Library** | Rewrite all tests |

**React Architecture Decisions:**
- Functional components with hooks (no class components)
- TypeScript strict mode enabled
- Component composition over inheritance
- Custom hooks for shared logic
- Context API for global state (auth, theme)
- Zustand for complex state (reservations, chat)

---

### 2.3 Database Stack

| Component | Current (E1) | Target (E2) | Migration Path |
|-----------|--------------|-------------|----------------|
| **Database** | PostgreSQL 15 | **PostgreSQL 16+** | In-place upgrade (schema compatible) |
| **Connection Pool** | HikariCP 5.0.1 | **HikariCP 6.x** | Update configuration |
| **Schema Management** | Flyway 9.22.3 | **Flyway 10.x** | Update migration scripts |

**Database Changes:**
- Schema remains unchanged (backward compatible)
- Add indexes for performance (if needed after load testing)
- Enable PostgreSQL 16 features (logical replication, monitoring)

---

### 2.4 Infrastructure Stack

| Component | Current (E1) | Target (E2) | Migration Path |
|-----------|--------------|-------------|----------------|
| **Container** | Docker 24.x | **Docker 27.x** | Update Dockerfile, multi-stage builds |
| **Orchestration** | docker-compose | **docker-compose + Kubernetes (optional)** | Add K8s manifests |
| **Monitoring** | None | **Prometheus + Grafana** | Add metrics endpoints |
| **Logging** | Plain text | **JSON structured logs** | Update Logback config |
| **Secrets** | Environment variables | **AWS Secrets Manager / Vault** | Externalize credentials |

---

## 3. Architecture Principles

### 3.1 Maintained Principles (from E1)
✅ **Layered Architecture** - Controller → Service → Repository → Entity  
✅ **Bounded Contexts** - Scheduling, Inventory, Customer Engagement, Platform  
✅ **Pessimistic Locking** - Prevent overselling (parts reservation)  
✅ **Idempotency** - RequestId prevents duplicate reservations  
✅ **Deterministic Locking** - Alphabetical order prevents deadlocks  

### 3.2 New Principles (E2)
🆕 **Virtual Threads** - Replace thread pools with virtual threads (Java 21)  
🆕 **Observability-First** - Metrics, traces, logs from day 1 (Spring Boot 4)  
🆕 **Component Composition** - React functional components with hooks  
🆕 **Type Safety** - TypeScript strict mode, no `any` types  
🆕 **Fast Feedback** - Vite HMR < 100ms, Vitest < 1s  

---

## 4. Build & Development Workflow

### 4.1 Backend Build Commands

```bash
# Build
mvn clean package -DskipTests

# Run tests
mvn test

# Run integration tests
mvn verify

# Run with virtual threads
java -jar target/serviceforge-backend-2.0.0.jar --spring.threads.virtual.enabled=true

# Run with observability
java -jar target/serviceforge-backend-2.0.0.jar --management.tracing.enabled=true
```

**Lint/Format:**
```bash
# Checkstyle (code style)
mvn checkstyle:check

# SpotBugs (static analysis)
mvn spotbugs:check

# Format code
mvn spotless:apply
```

---

### 4.2 Frontend Build Commands (React + Vite)

```bash
# Install dependencies
npm install

# Development server (HMR)
npm run dev
# → Vite dev server on http://localhost:5173

# Build for production
npm run build
# → Output: dist/

# Preview production build
npm run preview

# Type checking
npm run type-check
# → tsc --noEmit

# Lint
npm run lint
# → eslint . --ext ts,tsx --report-unused-disable-directives --max-warnings 0

# Format
npm run format
# → prettier --write "src/**/*.{ts,tsx,css}"

# Test
npm run test
# → vitest

# Test coverage
npm run test:coverage
# → vitest --coverage
```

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

---

### 4.3 Database Commands

```bash
# Start PostgreSQL 16
docker run -d -p 5432:5432 \
  -e POSTGRES_DB=serviceforge \
  -e POSTGRES_USER=serviceforge \
  -e POSTGRES_PASSWORD=<from-secrets-manager> \
  postgres:16-alpine

# Run migrations
mvn flyway:migrate

# Rollback migration
mvn flyway:undo
```

---

## 5. Security Architecture

### 5.1 E1 Security Findings (8 Issues)

| # | Finding | Severity | E2 Mitigation |
|---|---------|----------|---------------|
| **1** | 8 Angular CVEs (4 high, 4 moderate) | HIGH | ✅ **RESOLVED** - React 18.3+ has no known CVEs |
| **2** | No HTTPS | HIGH | ✅ **ADD** - TLS/SSL termination at load balancer |
| **3** | Hardcoded credentials (docker-compose.yml) | HIGH | ✅ **FIX** - AWS Secrets Manager integration |
| **4** | No authentication | MEDIUM | ✅ **ADD** - OAuth2/OIDC (optional, if multi-tenant) |
| **5** | No authorization | MEDIUM | ✅ **ADD** - RBAC with Spring Security |
| **6** | No rate limiting | MEDIUM | ✅ **ADD** - Bucket4j rate limiter |
| **7** | No monitoring | MEDIUM | ✅ **ADD** - Prometheus + Grafana |
| **8** | Spring Boot 3.2.5 age (8 months) | MEDIUM | ✅ **UPGRADE** - Spring Boot 4.0.x (latest) |

---

### 5.2 Target Security Controls

**Authentication (Optional - Internal-Only by Default):**
- OAuth2/OIDC integration (Keycloak, Auth0, Okta)
- JWT token validation
- Session management (stateless)

**Authorization:**
- Role-based access control (RBAC)
- Roles: DISPATCHER, TECHNICIAN, ADMIN
- Method-level security (@PreAuthorize)

**Data Protection:**
- HTTPS/TLS 1.3 (load balancer termination)
- Database credentials from AWS Secrets Manager
- API keys from environment variables (never hardcoded)
- PostgreSQL encryption at rest (AWS RDS)

**Input Validation:**
- Jakarta Bean Validation 3.1 (backend)
- Zod schema validation (frontend)
- SQL injection protection (JPA parameterized queries)
- XSS protection (React auto-escaping)

**Rate Limiting:**
- Bucket4j rate limiter (100 requests/minute per IP)
- Separate limits for chat endpoints (10 requests/minute)

**Monitoring & Alerting:**
- Prometheus metrics (request rate, error rate, latency)
- Grafana dashboards (system health, business metrics)
- PagerDuty alerts (5xx errors > 1%, latency > 1s)

---

## 6. Data Architecture

### 6.1 Entity Model (Unchanged from E1)

**Entities:**
1. **Technician** (id, name, region)
2. **Job** (id, technician_id, customer_name, start_time, end_time, status)
3. **Part** (id, name, on_hand_quantity)
4. **Reservation** (id, job_id, part_id, quantity, user_id, request_id, created_at, status)
5. **ChatPendingReservation** (request_id, job_id, sku, quantity, status, expires_at, result_json, created_at)

**Relationships:**
- Job.technician_id → Technician.id (foreign key)
- Reservation.job_id → Job.id (foreign key)
- Reservation.part_id → Part.id (foreign key)

**Constraints:**
- CHECK (start_time < end_time) on Job
- CHECK (quantity >= 1) on Reservation
- UNIQUE (request_id) on Reservation

---

### 6.2 Database Schema Changes

**No schema changes required** - PostgreSQL 15 → 16 is backward compatible

**Optional Performance Improvements:**
```sql
-- Add index for availability queries (if needed after load testing)
CREATE INDEX idx_jobs_technician_time ON jobs(technician_id, start_time, end_time);

-- Add index for reservation lookups
CREATE INDEX idx_reservations_job_id ON reservations(job_id);

-- Add index for chat proposals
CREATE INDEX idx_chat_proposals_expires_at ON chat_pending_reservations(expires_at) WHERE status = 'PENDING';
```

---

## 7. API Architecture

### 7.1 REST API (Unchanged Endpoints)

**All 11 endpoints remain unchanged** (backward compatible)

| Endpoint | Method | Feature | Status |
|----------|--------|---------|--------|
| `/api/technicians` | GET | Feature 1 | ✅ Rewrite controller |
| `/api/technicians/{id}/jobs` | GET | Feature 1 | ✅ Rewrite controller |
| `/api/technicians/availability` | GET | Feature 1 | ✅ Rewrite controller |
| `/api/technicians/{id}/jobs` | POST | Feature 1 | ✅ Rewrite controller |
| `/api/jobs/{jobId}/reservations` | GET | Feature 2 | ✅ Rewrite controller |
| `/api/jobs/{jobId}/parts/{partId}/availability` | GET | Feature 2 | ✅ Rewrite controller |
| `/api/jobs/{jobId}/reservations` | POST | Feature 2 | ✅ Rewrite controller |
| `/api/jobs/{jobId}/reservations/batch` | POST | Feature 2 | ✅ Rewrite controller |
| `/api/chat/turn` | POST | Feature 3 | ✅ Rewrite controller |
| `/api/chat/proposals/confirm` | POST | Feature 3 | ✅ Rewrite controller |
| `/api/chat/proposals/cancel` | POST | Feature 3 | ✅ Rewrite controller |

**API Versioning:** Add `/api/v1/` prefix (future-proof)

---

### 7.2 Spring Boot 4 Controller Changes

**Old (Spring Boot 3):**
```java
@RestController
@RequestMapping("/api/technicians")
public class TechnicianController {
    @GetMapping
    public List<TechnicianDto> list() { ... }
}
```

**New (Spring Boot 4):**
```java
@RestController
@RequestMapping("/api/v1/technicians")
@Observed(name = "technician.controller") // New observability
public class TechnicianController {
    @GetMapping
    @RateLimiter(name = "default") // New rate limiting
    public List<TechnicianDto> list() { ... }
}
```

---

## 8. Observability Architecture

### 8.1 Metrics (Prometheus)

**Spring Boot Actuator Endpoints:**
- `/actuator/health` - Health check
- `/actuator/metrics` - Prometheus metrics
- `/actuator/info` - Application info

**Custom Metrics:**
- `serviceforge_reservations_total` - Total reservations created
- `serviceforge_reservations_failed` - Failed reservations (insufficient stock)
- `serviceforge_chat_turns_total` - Total chat turns
- `serviceforge_jobs_booked_total` - Total jobs booked

**JVM Metrics (Java 21):**
- Virtual thread count
- Heap usage
- GC pauses

---

### 8.2 Tracing (Micrometer)

**Distributed Tracing:**
- Trace ID propagation (HTTP headers)
- Span creation for each service method
- Integration with Zipkin/Jaeger (optional)

**Example Trace:**
```
POST /api/jobs/1/reservations
  ├─ ReservationController.reserve()
  ├─ PartsReservationService.reserve()
  │  ├─ PartRepository.findById() [DB query]
  │  ├─ ReservationCritic.approve() [business rule]
  │  └─ ReservationRepository.save() [DB insert]
  └─ Response 201 Created
```

---

### 8.3 Logging (Structured JSON)

**Logback Configuration:**
```xml
<appender name="JSON" class="ch.qos.logback.core.ConsoleAppender">
  <encoder class="net.logstash.logback.encoder.LogstashEncoder">
    <includeMdc>true</includeMdc>
    <includeContext>false</includeContext>
  </encoder>
</appender>
```

**Log Fields:**
- `timestamp` - ISO 8601
- `level` - INFO, WARN, ERROR
- `logger` - Class name
- `message` - Log message
- `trace_id` - Distributed trace ID
- `span_id` - Span ID
- `user_id` - User identity (if authenticated)

---

## 9. Component Mapping (Angular → React)

### 9.1 Feature 1: Technician Availability

| Legacy (Angular) | Target (React) | Migration Notes |
|------------------|----------------|-----------------|
| `TechnicianCalendarComponent` | `TechnicianCalendar.tsx` | Rewrite with React hooks, use MUI DatePicker |
| `TechnicianService` | `useTechnicians()` hook | Custom hook with Axios, React Query for caching |
| `technician.service.ts` | `api/technicians.ts` | Axios client, TypeScript interfaces |
| `technician-calendar.component.html` | JSX in `TechnicianCalendar.tsx` | Replace Angular templates with JSX |
| `technician-calendar.component.css` | `TechnicianCalendar.module.css` | CSS Modules for scoped styles |

**State Management:**
- Angular: RxJS BehaviorSubject
- React: Zustand store + React Query

**Example React Component:**
```tsx
// TechnicianCalendar.tsx
import { useTechnicians } from '@/hooks/useTechnicians'
import { DatePicker } from '@mui/x-date-pickers'

export function TechnicianCalendar() {
  const { technicians, isLoading } = useTechnicians()
  const [selectedDate, setSelectedDate] = useState(new Date())
  
  if (isLoading) return <CircularProgress />
  
  return (
    <Box>
      <DatePicker value={selectedDate} onChange={setSelectedDate} />
      <TechnicianList technicians={technicians} />
    </Box>
  )
}
```

---

### 9.2 Feature 2: Parts Reservation

| Legacy (Angular) | Target (React) | Migration Notes |
|------------------|----------------|-----------------|
| N/A (MCP only) | `PartsReservation.tsx` | **NEW** - Build React UI for MCP feature |
| N/A | `useReservations()` hook | Custom hook with Axios |
| N/A | `api/reservations.ts` | Axios client |

**New React UI:**
- Part search with autocomplete (MUI Autocomplete)
- Quantity input with validation (React Hook Form)
- Reservation confirmation dialog (MUI Dialog)
- Real-time stock updates (React Query polling)

---

### 9.3 Feature 3: Chat Interface

| Legacy (Angular) | Target (React) | Migration Notes |
|------------------|----------------|-----------------|
| `ChatComponent` | `Chat.tsx` | Rewrite with React hooks, use MUI TextField |
| `ChatService` | `useChat()` hook | Custom hook with Axios, Zustand for messages |
| `chat.component.html` | JSX in `Chat.tsx` | Replace Angular templates with JSX |
| `chat.component.css` | `Chat.module.css` | CSS Modules |

**State Management:**
- Angular: RxJS BehaviorSubject for messages
- React: Zustand store for messages + proposals

**Example React Component:**
```tsx
// Chat.tsx
import { useChat } from '@/hooks/useChat'
import { TextField, Button, Box } from '@mui/material'

export function Chat() {
  const { messages, sendMessage, isLoading } = useChat()
  const [input, setInput] = useState('')
  
  const handleSend = () => {
    sendMessage(input)
    setInput('')
  }
  
  return (
    <Box>
      <MessageList messages={messages} />
      <TextField 
        value={input} 
        onChange={(e) => setInput(e.target.value)}
        disabled={isLoading}
      />
      <Button onClick={handleSend} disabled={isLoading}>
        Send
      </Button>
    </Box>
  )
}
```

---

### 9.4 Shared Components

| Legacy (Angular) | Target (React) | Migration Notes |
|------------------|----------------|-----------------|
| `AppComponent` | `App.tsx` | Root component, React Router setup |
| `HeaderComponent` | `Header.tsx` | Navigation bar with MUI AppBar |
| `ErrorComponent` | `ErrorBoundary.tsx` | React error boundary |
| `LoadingComponent` | `Loading.tsx` | MUI CircularProgress |

---

## 10. Testing Strategy

### 10.1 Backend Testing (Java 21 + Spring Boot 4)

**Unit Tests (JUnit 5 + Mockito):**
- Service layer tests (85% coverage maintained)
- Repository tests (in-memory H2)
- Business rule tests (ReservationCritic)

**Integration Tests (Spring Boot Test):**
- Controller tests (@WebMvcTest)
- Full stack tests (@SpringBootTest)
- Database tests (Testcontainers PostgreSQL 16)

**Equivalence Tests:**
- Compare E1 vs E2 API responses (JSON diff)
- Compare E1 vs E2 database state (SQL queries)

---

### 10.2 Frontend Testing (React + Vitest)

**Unit Tests (Vitest + React Testing Library):**
- Component tests (user interactions)
- Hook tests (custom hooks)
- Utility tests (formatters, validators)

**Integration Tests:**
- API integration tests (MSW mock server)
- Form submission tests
- Navigation tests (React Router)

**Equivalence Tests:**
- Compare E1 Angular vs E2 React screenshots (Percy, Chromatic)
- Compare E1 vs E2 user flows (Playwright)

**Target Coverage:** 80% (match E1 backend coverage)

---

### 10.3 E2E Testing (Playwright)

**Critical User Flows:**
1. Book a job for a technician
2. Reserve parts for a job
3. Chat with AI agent to reserve parts
4. Confirm/cancel chat proposal

**Equivalence Validation:**
- Run same test suite against E1 (Angular) and E2 (React)
- Assert identical outcomes (database state, API responses)

---

## 11. Migration Risks & Mitigations

| Risk | Impact | Probability | Mitigation |
|------|--------|-------------|------------|
| **Frontend rewrite breaks behavior** | HIGH | MEDIUM | Equivalence testing, parallel run |
| **Spring Boot 4 breaking changes** | HIGH | MEDIUM | Thorough testing, rollback plan |
| **Java 21 virtual threads issues** | MEDIUM | LOW | Load testing, fallback to platform threads |
| **React state management complexity** | MEDIUM | MEDIUM | Use Zustand (simpler than Redux) |
| **Timeline overrun (20-24 weeks)** | HIGH | HIGH | Agile sprints, MVP-first approach |
| **Team learning curve (React)** | MEDIUM | HIGH | Training, pair programming, code reviews |
| **PostgreSQL 16 upgrade issues** | LOW | LOW | Test in staging, backup/restore plan |

---

## 12. Success Criteria

### 12.1 Functional Equivalence
✅ All 11 API endpoints return identical responses (JSON diff)  
✅ All 3 features work identically (E2E tests pass)  
✅ All business rules preserved (pessimistic locking, idempotency, travel buffer)  
✅ Database state identical after same operations  

### 12.2 Performance
✅ P95 response time ≤ E1 baseline (or better with virtual threads)  
✅ Throughput ≥ E1 baseline  
✅ Frontend load time ≤ E1 baseline (Vite should be faster)  

### 12.3 Quality
✅ Backend test coverage ≥ 85% (maintain E1 level)  
✅ Frontend test coverage ≥ 80% (improve from E1's 0%)  
✅ Zero high/critical CVEs (React 18.3+ has none)  
✅ SonarQube quality gate passed  

### 12.4 Operational
✅ Monitoring dashboards operational (Prometheus + Grafana)  
✅ Structured logging enabled (JSON format)  
✅ CI/CD pipeline automated (GitHub Actions)  
✅ Secrets externalized (AWS Secrets Manager)  

---

## 13. Open Questions & Assumptions

### Assumptions
1. ✅ **Internal-only deployment** - No authentication required (can add later)
2. ✅ **Single-tenant** - No multi-tenancy support needed
3. ✅ **PostgreSQL 16 compatible** - Schema unchanged
4. ✅ **Team has React experience** - Or willing to learn
5. ✅ **20-24 week timeline acceptable** - Business can wait

### Open Questions
1. ❓ **Authentication strategy** - OAuth2/OIDC or stay internal-only?
2. ❓ **Deployment model** - Docker Compose or Kubernetes?
3. ❓ **Monitoring backend** - Prometheus or AWS CloudWatch?
4. ❓ **Secrets management** - AWS Secrets Manager or HashiCorp Vault?
5. ❓ **React state library** - Zustand, Redux, or Context API only?

**NEEDS-EVIDENCE:** Performance baseline (no load tests in E1)

---

## 14. Next Steps

1. ✅ **Review & Approve** this target architecture
2. ✅ **Review ADR Log** (ADR-STACK-001 to ADR-STACK-004)
3. ✅ **Review C4 Diagrams** (target state)
4. ✅ **Create Implementation Plan** (20-24 week sprint plan)
5. ✅ **Set up development environment** (Java 21, React, Vite)
6. ✅ **Begin Sprint 1** (Backend migration - Java 21 + Spring Boot 4)

---

**Document Owner:** Architecture Team  
**Approval Required:** Tech Lead, Product Owner  
**Traceability:** E1 baseline in `docs/reverse-engineering/EXECUTIVE-SUMMARY.md`
