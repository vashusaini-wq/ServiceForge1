# Feature Stories

**Generated:** 2026-12-10  
**Source:** E1 Acceptance Criteria (docs/reverse-engineering/16-acceptance-criteria.md)

---

## Story 1: Technician Availability Management

**ID:** S1  
**As a** dispatcher  
**I want** to view technician availability and book jobs  
**So that** I can schedule work without conflicts

**Acceptance Criteria:**
- AC1.1: List all technicians (TC1.1.1-TC1.1.3)
- AC1.2: Get technician's jobs (TC1.2.1-TC1.2.5)
- AC1.3: Get available time slots (TC1.3.1-TC1.3.6)
- AC1.4: Book job without conflict (TC1.4.1-TC1.4.7)
- AC1.5: Detect booking conflicts (TC1.5.1-TC1.5.5)
- AC1.6: Enforce database constraints (TC1.6.1-TC1.6.3)

**Module Mapping:**
- TechnicianAvailabilityService
- TechnicianController
- TechnicianRepository, JobRepository
- Technician, Job entities

---

## Story 2: Parts Inventory Reservation

**ID:** S2  
**As a** dispatcher  
**I want** to reserve parts for scheduled jobs  
**So that** technicians have required materials

**Acceptance Criteria:**
- AC2.1: Get reservations for job (TC2.1.1-TC2.1.5)
- AC2.2: Get part availability (TC2.2.1-TC2.2.6)
- AC2.3: Reserve part with sufficient stock (TC2.3.1-TC2.3.6)
- AC2.4: Reject insufficient stock (TC2.4.1-TC2.4.5)
- AC2.5: Validate reservation requests (TC2.5.1-TC2.5.7)
- AC2.6: Handle idempotent requests (TC2.6.1-TC2.6.4)
- AC2.7: Prevent overselling (TC2.7.1-TC2.7.4)

**Module Mapping:**
- PartsReservationService
- ReservationController
- PartRepository, ReservationRepository
- Part, Reservation entities
- ReservationCritic

---

## Story 3: Batch Parts Reservation

**ID:** S3  
**As an** AI agent  
**I want** to reserve multiple parts atomically  
**So that** I can fulfill complex requests efficiently

**Acceptance Criteria:**
- AC2.8: Reserve all available parts (TC2.8.1-TC2.8.5)
- AC2.9: Handle partial success (TC2.9.1-TC2.9.6)
- AC2.10: Validate batch requests (TC2.10.1-TC2.10.6)
- AC2.11: Prevent deadlocks (TC2.11.1-TC2.11.4)
- AC2.12: Enforce database constraints (TC2.12.1-TC2.12.4)

**Module Mapping:**
- PartsReservationService (batch methods)
- ReservationController
- PartRepository, ReservationRepository

---

## Story 4: Conversational Reservation Interface

**ID:** S4  
**As a** dispatcher  
**I want** to reserve parts through natural language chat  
**So that** I can work more efficiently

**Acceptance Criteria:**
- AC3.1: Handle simple queries (TC3.1.1-TC3.1.5)
- AC3.2: Generate reservation proposals (TC3.2.1-TC3.2.6)
- AC3.3: Use conversation context (TC3.3.1-TC3.3.4)
- AC3.4: Validate chat requests (TC3.4.1-TC3.4.2)
- AC3.5: Confirm proposals (TC3.5.1-TC3.5.6)
- AC3.6: Validate confirmations (TC3.6.1-TC3.6.5)
- AC3.7: Cancel proposals (TC3.7.1-TC3.7.5)
- AC3.8: Expire old proposals (TC3.8.1-TC3.8.4)

**Module Mapping:**
- ChatOrchestrator
- ChatController
- ChatPendingReservationRepository
- OpenAiChatClient, McpStdioClient

---

## Story 5: Security Hardening

**ID:** S5 (EPIC-1)  
**As a** security officer  
**I want** zero critical vulnerabilities  
**So that** the system is safe to deploy

**Acceptance Criteria:**
- npm audit shows 0 vulnerabilities
- All HTTP traffic redirected to HTTPS
- No secrets in code or config files
- Security headers present (HSTS, CSP, X-Frame-Options)

**Module Mapping:**
- Frontend Core (Angular upgrade)
- Backend Core (Spring Security)
- Infrastructure (nginx, Secrets Manager)

---

## Story 6: Observability

**ID:** S6 (EPIC-2)  
**As an** SRE  
**I want** real-time metrics and structured logs  
**So that** I can troubleshoot issues quickly

**Acceptance Criteria:**
- Prometheus metrics exported
- Grafana dashboards for system health + business metrics
- JSON logs with correlation IDs
- Alerting rules configured

**Module Mapping:**
- Backend Core (Actuator, Logback)
- Infrastructure (Prometheus, Grafana, Loki)

---

## Story 7: Reliability

**ID:** S7 (EPIC-3)  
**As a** dispatcher  
**I want** the system to handle failures gracefully  
**So that** I can continue working

**Acceptance Criteria:**
- Circuit breaker for OpenAI API (fallback message)
- Retry logic for transient failures
- Database backups automated (daily full + WAL)
- Restore tested (RTO < 4 hours)

**Module Mapping:**
- ChatOrchestrator (circuit breaker)
- MCP Server (retry logic)
- Database (backup automation)

---

## Story 8: Quality

**ID:** S8 (EPIC-4)  
**As a** developer  
**I want** comprehensive tests  
**So that** I can refactor with confidence

**Acceptance Criteria:**
- 85%+ backend test coverage (JaCoCo)
- 85%+ frontend test coverage (Karma)
- E2E tests for all user flows (Playwright)
- Load tests pass (50 users, P95 < 500ms)

**Module Mapping:**
- TechnicianCalendarComponent (unit + E2E tests)
- ChatComponent (unit + E2E tests)
- Backend (integration tests)

---

**Total Stories:** 8 (4 functional, 4 EPICs)
