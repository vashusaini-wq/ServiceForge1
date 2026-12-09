# Phase 2.3: Define Bounded Contexts

**Status:** ✅ Complete  
**Generated:** 2026-12-09  
**Evidence Source:** Package structure + service layer analysis + business capability mapping

---

## Overview

ServiceForge is organized into **4 bounded contexts** based on business capabilities. This analysis groups modules by their business purpose, not by technical layers.

**Methodology:** Analyzed package structure, service responsibilities, and data ownership to identify natural business boundaries.

---

## Bounded Context Map

```
┌─────────────────────────────────────────────────────────────────┐
│                      ServiceForge Platform                       │
└─────────────────────────────────────────────────────────────────┘
                                 │
                ┌────────────────┼────────────────┐
                │                │                │
                ▼                ▼                ▼
    ┌───────────────────┐  ┌──────────────┐  ┌──────────────┐
    │   Scheduling      │  │  Inventory   │  │  Customer    │
    │   Context         │  │  Context     │  │  Engagement  │
    └───────────────────┘  └──────────────┘  └──────────────┘
            │                      │                  │
            │                      │                  │
            ▼                      ▼                  ▼
    Technician Availability   Parts Reservation   Chat Interface
    Job Booking               Stock Management     (Incomplete)
```

---

## Context 1: Scheduling Context

**Business Capability:** Manage technician schedules and job assignments

**Ubiquitous Language:**
- **Technician:** Field service worker with a geographic region
- **Job:** Service appointment with a customer
- **Availability:** Open time slots in a technician's schedule
- **Booking:** Assigning a job to a technician's schedule
- **Conflict:** Overlapping time slots for the same technician

**Entities Owned:**
- `Technician` (aggregate root)
- `Job` (aggregate root)
- `JobStatus` enum

**Services:**
- `TechnicianAvailabilityService` — calculates available time slots, books jobs

**Repositories:**
- `TechnicianRepository` — CRUD for technicians
- `JobRepository` — CRUD for jobs, queries by technician and time range

**Controllers:**
- `TechnicianController` — REST API for technician availability and job booking
- `JobController` — REST API for job management (⚠️ dead code candidate)

**MCP Tools:**
- `get_technician_availability` — AI agent queries available time slots

**Frontend Components:**
- `TechnicianCalendarComponent` — UI for viewing and booking jobs

**Business Rules:**
- Jobs must have start time before end time
- Only SCHEDULED jobs can have parts reserved
- Technicians cannot have overlapping jobs (⚠️ not enforced by database)

**Dependencies:**
- **None** (independent context)

**Evidence:**
- Package: `com.serviceforge.model.{Technician, Job, JobStatus}`
- Service: `TechnicianAvailabilityService.java`
- Controller: `TechnicianController.java`, `JobController.java`
- MCP: `mcp-server/src/index.ts` lines 100-150

---

## Context 2: Inventory Context

**Business Capability:** Manage parts inventory and reservations

**Ubiquitous Language:**
- **Part:** Inventory item with a SKU and stock quantity
- **Stock:** On-hand quantity of a part
- **Reservation:** Allocation of parts to a specific job
- **Availability:** Stock minus active reservations
- **Idempotency Key:** Request ID that prevents duplicate reservations
- **Batch Reservation:** Multiple part reservations processed atomically
- **Overselling:** Reserving more parts than available (prevented by pessimistic locking)

**Entities Owned:**
- `Part` (aggregate root)
- `Reservation` (aggregate root)
- `ReservationStatus` enum

**Services:**
- `PartsReservationService` — reserves parts, calculates availability
- `ReservationCritic` — business rule validation for reservations
- `RuleBasedReservationCritic` — default implementation (job must be SCHEDULED)

**Repositories:**
- `PartRepository` — CRUD for parts, pessimistic locking for updates
- `ReservationRepository` — CRUD for reservations, queries by job and part

**Controllers:**
- `ReservationController` — REST API for part reservations (single and batch)
- `PartController` — REST API for part management (⚠️ dead code candidate)

**MCP Tools:**
- `get_part_stock` — AI agent queries part availability
- `reserve_part_for_job` — AI agent reserves parts

**Frontend Components:**
- **None** (no UI for parts reservation yet)

**Business Rules:**
- Reservations require a SCHEDULED job
- Reservations are idempotent (same request_id returns existing reservation)
- Reservations with same request_id but different payload return 409 Conflict
- Batch reservations process independently (partial success allowed)
- Parts locked in deterministic order (prevents deadlocks)
- Stock cannot go negative (database CHECK constraint)

**Dependencies:**
- **Scheduling Context** (reservations reference jobs)
  - Relationship: `Reservation.job_id` → `Job.id`
  - Coupling: Weak (foreign key only, no object reference)

**Evidence:**
- Package: `com.serviceforge.model.{Part, Reservation, ReservationStatus}`
- Service: `PartsReservationService.java`, `ReservationCritic.java`
- Controller: `ReservationController.java`, `PartController.java`
- MCP: `mcp-server/src/index.ts` lines 150-250

---

## Context 3: Customer Engagement Context

**Business Capability:** Conversational interface for reservation requests (incomplete)

**Ubiquitous Language:**
- **Chat Turn:** User message and assistant response
- **Pending Reservation:** Temporary reservation proposal awaiting confirmation
- **Proposal:** AI-generated reservation suggestion
- **Confirmation:** User approval of a pending reservation
- **Expiration:** Pending reservations expire after 10 minutes

**Entities Owned:**
- `ChatPendingReservation` (aggregate root)
- `PendingReservationStatus` enum

**Services:**
- `ChatOrchestrator` — manages chat conversation flow
- `OpenAiChatClient` — integrates with OpenAI API
- `McpStdioClient` — integrates with MCP server for tool calls

**Repositories:**
- `ChatPendingReservationRepository` — CRUD for pending reservations

**Controllers:**
- `ChatController` — REST API for chat interface (⚠️ dead code candidate)

**Frontend Components:**
- `ChatComponent` — UI for chat interface (⚠️ dead code candidate)
- `ChatService` — HTTP client for chat API (⚠️ dead code candidate)

**Business Rules:**
- Pending reservations expire after 10 minutes
- Confirmation calls `PartsReservationService.reserve()` (delegates to Inventory Context)
- Status transitions: PENDING → CONFIRMED/CANCELED/EXPIRED/FAILED

**Dependencies:**
- **Inventory Context** (confirmation creates real reservations)
  - Relationship: `ChatOrchestrator.confirmPendingReservation()` → `PartsReservationService.reserve()`
  - Coupling: Strong (direct service call)
- **Scheduling Context** (pending reservations reference jobs)
  - Relationship: `ChatPendingReservation.job_id` → `Job.id` (no foreign key)
  - Coupling: Weak (ID reference only)

**Dead Code Status:** ⚠️ **Likely incomplete feature** — entities and services exist, but no active entry points found in Phase 1 code graph analysis.

**Evidence:**
- Package: `com.serviceforge.model.{ChatPendingReservation, PendingReservationStatus}`
- Service: `ChatOrchestrator.java`, `OpenAiChatClient.java`, `McpStdioClient.java`
- Controller: `ChatController.java`
- Frontend: `frontend/src/app/chat/`

---

## Context 4: Platform Context

**Business Capability:** Cross-cutting infrastructure and shared utilities

**Ubiquitous Language:**
- **API Error:** Standardized error response format
- **Exception Handler:** Global error mapping to HTTP status codes
- **Seed Data:** Initial test fixtures for development

**Entities Owned:**
- **None** (no domain entities)

**Services:**
- `SeedDataInitializer` — loads test data on startup

**Controllers:**
- `ApiExceptionHandler` — global exception handling

**DTOs:**
- `ApiError` — standardized error response
- All request/response DTOs (shared across contexts)

**Business Rules:**
- 400 Bad Request for validation errors
- 404 Not Found for missing resources
- 409 Conflict for idempotency violations
- 500 Internal Server Error for unexpected failures

**Dependencies:**
- **All Contexts** (provides shared infrastructure)

**Evidence:**
- Package: `com.serviceforge.dto.*`, `com.serviceforge.controller.ApiExceptionHandler`
- Service: `SeedDataInitializer.java`

---

## Context Relationships

### Scheduling → Inventory (Weak Coupling)
- **Relationship:** Reservations reference jobs by ID
- **Direction:** Inventory depends on Scheduling
- **Coupling Strength:** Weak (foreign key only, no object reference)
- **Integration:** Database foreign key constraint

### Customer Engagement → Inventory (Strong Coupling)
- **Relationship:** Chat confirmation calls reservation service
- **Direction:** Customer Engagement depends on Inventory
- **Coupling Strength:** Strong (direct service call)
- **Integration:** In-process method call

### Customer Engagement → Scheduling (Weak Coupling)
- **Relationship:** Pending reservations reference jobs by ID
- **Direction:** Customer Engagement depends on Scheduling
- **Coupling Strength:** Weak (ID reference only, no foreign key)
- **Integration:** No enforcement (⚠️ referential integrity not guaranteed)

### Platform → All Contexts (Shared Kernel)
- **Relationship:** All contexts use shared DTOs and error handling
- **Direction:** All contexts depend on Platform
- **Coupling Strength:** Strong (shared code)
- **Integration:** Compile-time dependency

---

## Context Isolation

### Data Ownership
- ✅ Each context owns its entities (no shared tables)
- ✅ No cross-context JPA relationships (denormalized design)
- ⚠️ Shared DTO package (not isolated by context)

### Service Isolation
- ✅ Scheduling services do not call Inventory services
- ⚠️ Customer Engagement calls Inventory services (acceptable for orchestration)
- ✅ No circular dependencies between contexts

### API Isolation
- ✅ Each context has its own REST controllers
- ✅ MCP tools map cleanly to contexts (Scheduling and Inventory only)
- ⚠️ Frontend components not isolated by context (single Angular app)

---

## Anti-Corruption Layers

### None Implemented
- No explicit anti-corruption layers between contexts
- Direct service calls and shared DTOs used
- Acceptable for a monolithic application

### Future Considerations
- If contexts are extracted to microservices, add:
  - API gateways for external integration
  - Event-driven communication for async workflows
  - Separate DTOs per context (no shared DTO package)

---

## Context Maturity

| Context | Maturity | Evidence |
|---------|----------|----------|
| **Scheduling** | ✅ **Production-ready** | Feature 1 complete, tested, documented |
| **Inventory** | ✅ **Production-ready** | Feature 2 complete, tested, documented |
| **Customer Engagement** | ⚠️ **Incomplete** | Entities exist, no active entry points |
| **Platform** | ✅ **Production-ready** | Shared infrastructure stable |

---

## Bounded Context Checklist

| Criterion | Scheduling | Inventory | Customer Engagement | Platform |
|-----------|------------|-----------|---------------------|----------|
| Clear business capability | ✅ | ✅ | ✅ | ✅ |
| Owns entities | ✅ | ✅ | ✅ | ❌ |
| Has services | ✅ | ✅ | ✅ | ✅ |
| Has repositories | ✅ | ✅ | ✅ | ❌ |
| Has controllers | ✅ | ✅ | ⚠️ (unused) | ✅ |
| Has frontend UI | ✅ | ❌ | ⚠️ (unused) | N/A |
| Has MCP tools | ✅ | ✅ | ❌ | N/A |
| Ubiquitous language defined | ✅ | ✅ | ✅ | ✅ |
| Business rules documented | ✅ | ✅ | ✅ | ✅ |
| Dependencies identified | ✅ | ✅ | ✅ | ✅ |

---

## Recommendations

### 1. Isolate DTOs by Context
**Current:** All DTOs in `com.serviceforge.dto` package  
**Recommendation:** Move DTOs to context-specific packages:
- `com.serviceforge.scheduling.dto`
- `com.serviceforge.inventory.dto`
- `com.serviceforge.engagement.dto`

**Benefit:** Clearer ownership, easier to extract to microservices

---

### 2. Complete or Remove Customer Engagement Context
**Current:** Entities and services exist, but no active entry points  
**Recommendation:** Either:
- Complete the chat feature (add controller endpoints, wire up frontend)
- Remove dead code (ChatController, ChatComponent, ChatOrchestrator)

**Benefit:** Reduces maintenance burden, clarifies system scope

---

### 3. Add Anti-Corruption Layer for Customer Engagement → Inventory
**Current:** Direct service call from `ChatOrchestrator` to `PartsReservationService`  
**Recommendation:** Introduce a facade or adapter:
- `InventoryFacade` with methods specific to chat use cases
- Isolates Customer Engagement from Inventory implementation details

**Benefit:** Easier to change Inventory internals without breaking chat

---

### 4. Enforce Referential Integrity for ChatPendingReservation
**Current:** `ChatPendingReservation.job_id` has no foreign key constraint  
**Recommendation:** Either:
- Add foreign key constraint to `jobs(id)`
- Remove the field if not needed

**Benefit:** Prevents orphaned pending reservations

---

## Next Steps

- **Phase 2.4:** Extract business rules (validation logic → business language)
- **Phase 2.5:** Build domain glossary (technical ↔ business terminology)

---

**Deliverable:** Bounded context map with business capability alignment  
**Confidence:** High (package structure and service responsibilities analyzed)  
**Context Count:** 4 (Scheduling, Inventory, Customer Engagement, Platform)
