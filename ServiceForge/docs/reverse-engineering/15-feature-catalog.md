# Phase 4.2: Feature Catalog (Functional Requirements)

**Status:** ✅ Complete  
**Generated:** 2026-12-09  
**Evidence Source:** Existing feature specs + code analysis + Phase 2 domain analysis

---

## Overview

This document catalogs **all features** in ServiceForge with complete inputs, outputs, validations, errors, business rules, and data impacts. No invented functionality is included — everything is based on evidence from the codebase.

**Methodology:** Extracted features from existing specs, controllers, services, and Phase 2 domain analysis.

---

## Feature Catalog Summary

| Feature | Status | Entry Points | Business Value |
|---------|--------|--------------|----------------|
| **Feature 1: Technician Availability** | ✅ Complete | Frontend + MCP | High (core workflow) |
| **Feature 2: Parts Reservation** | ✅ Complete | MCP only | High (core workflow) |
| **Feature 3: Chat Interface** | ✅ Active | Frontend only | Medium (AI enhancement) |

**Total Features:** 3 (all active)

---

## Feature 1: Technician Availability Calendar

### Overview
**Intent:** Let a technician's job commitments be scheduled and checked for conflicts.

**Status:** ✅ **Complete** (pre-baked reference feature)

**Entry Points:**
- Frontend: `TechnicianCalendarComponent` → `TechnicianService` → `TechnicianController`
- MCP: `get_technician_availability` → `TechnicianController`

**Bounded Context:** Scheduling Context

---

### Use Cases

#### UC1.1: List All Technicians
**Actor:** Dispatcher, AI Agent  
**Trigger:** User opens calendar, AI agent queries availability

**Inputs:**
- None

**Outputs:**
```json
[
  {
    "id": 1,
    "name": "Alex Rivera",
    "region": "North"
  }
]
```

**Validations:**
- None (read-only)

**Errors:**
- None (always returns empty array if no technicians)

**Business Rules:**
- None

**Data Impacts:**
- Read: `technicians` table

**API Endpoint:** `GET /api/technicians`

---

#### UC1.2: Get Technician's Jobs
**Actor:** Dispatcher, AI Agent  
**Trigger:** User selects technician, AI agent checks availability

**Inputs:**
- `technicianId` (path parameter, required, BIGINT)

**Outputs:**
```json
[
  {
    "id": 1,
    "technicianId": 1,
    "customerName": "Acme Corp",
    "startTime": "2026-12-10T09:00:00",
    "endTime": "2026-12-10T11:00:00",
    "status": "SCHEDULED"
  }
]
```

**Validations:**
- `technicianId` must exist

**Errors:**
- `404 Not Found` - Technician does not exist

**Business Rules:**
- Jobs are sorted by start time (ascending)

**Data Impacts:**
- Read: `jobs` table (filtered by `technician_id`)

**API Endpoint:** `GET /api/technicians/{id}/jobs`

---

#### UC1.3: Get Available Time Slots
**Actor:** Dispatcher, AI Agent  
**Trigger:** User checks availability, AI agent plans schedule

**Inputs:**
- `technicianId` (query parameter, required, BIGINT)
- `startTime` (query parameter, required, ISO 8601 datetime)
- `endTime` (query parameter, required, ISO 8601 datetime)

**Outputs:**
```json
[
  {
    "start": "2026-12-10T09:00:00",
    "end": "2026-12-10T11:00:00"
  },
  {
    "start": "2026-12-10T14:00:00",
    "end": "2026-12-10T17:00:00"
  }
]
```

**Validations:**
- `technicianId` must exist
- `startTime` must be before `endTime`

**Errors:**
- `400 Bad Request` - Invalid time range
- `404 Not Found` - Technician does not exist

**Business Rules:**
- **Rule S1:** Start time must be before end time
- **Travel Buffer:** Each job reserves `[start, end + 45 minutes)` (half-open interval)
- Available slots exclude reserved intervals

**Data Impacts:**
- Read: `jobs` table (filtered by `technician_id` and time range)

**API Endpoint:** `GET /api/technicians/availability?technicianId={id}&startTime={start}&endTime={end}`

---

#### UC1.4: Book a Job
**Actor:** Dispatcher  
**Trigger:** User books a job for a technician

**Inputs:**
```json
{
  "technicianId": 1,
  "customerName": "Acme Corp",
  "startTime": "2026-12-10T09:00:00",
  "endTime": "2026-12-10T11:00:00"
}
```

**Outputs:**
```json
{
  "id": 1,
  "technicianId": 1,
  "customerName": "Acme Corp",
  "startTime": "2026-12-10T09:00:00",
  "endTime": "2026-12-10T11:00:00",
  "status": "SCHEDULED"
}
```

**Validations:**
- `technicianId` must exist
- `customerName` must not be blank
- `startTime` must be before `endTime`
- No overlapping jobs for the same technician

**Errors:**
- `400 Bad Request` - Invalid time range or missing customer name
- `404 Not Found` - Technician does not exist
- `409 Conflict` - Time conflict with existing job

**Business Rules:**
- **Rule S1:** Start time must be before end time (database CHECK constraint)
- **Rule S2:** Technician cannot have overlapping jobs (application check, ⚠️ race condition)
- **Travel Buffer:** Each job reserves `[start, end + 45 minutes)` (half-open interval)
- **Rule S3:** Only SCHEDULED jobs can have parts reserved (enforced by Feature 2)

**Data Impacts:**
- Write: `jobs` table (insert new job with SCHEDULED status)

**API Endpoint:** `POST /api/technicians/{id}/jobs` (via TechnicianController)

**⚠️ Known Issue:** Race condition possible (no pessimistic locking, see Phase 2.2)

---

### Data Model

**Entities:**
- `Technician` (id, name, region)
- `Job` (id, technician_id, customer_name, start_time, end_time, status)
- `JobStatus` enum (SCHEDULED, COMPLETED, CANCELLED)

**Relationships:**
- `Job.technician_id` → `Technician.id` (foreign key, not mapped in JPA)

---

### Artifacts
- `TechnicianAvailabilityService.java` (service layer)
- `TechnicianController.java` (REST API)
- `Technician.java`, `Job.java`, `JobStatus.java` (entities)
- `TechnicianRepository.java`, `JobRepository.java` (repositories)
- `TechnicianAvailabilityServiceTest.java` (tests)
- `TechnicianCalendarComponent` (Angular UI)
- `TechnicianService` (Angular HTTP client)
- `get_technician_availability` (MCP tool)

---

## Feature 2: Parts Reservation

### Overview
**Intent:** Let a dispatcher check available stock for parts needed by an already scheduled job, then reserve requested quantities against that job.

**Status:** ✅ **Complete** (MCP integration only, no frontend UI)

**Entry Points:**
- MCP: `get_part_stock`, `reserve_part_for_job` → `ReservationController`

**Bounded Context:** Inventory Context

---

### Use Cases

#### UC2.1: Get Reservations for Job
**Actor:** Dispatcher, AI Agent  
**Trigger:** User checks what parts are reserved for a job

**Inputs:**
- `jobId` (path parameter, required, BIGINT)

**Outputs:**
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "jobId": 1,
    "partId": "FILTER-001",
    "quantity": 2,
    "userId": "dispatcher",
    "requestId": "req-123",
    "createdAt": "2026-12-09T10:00:00Z",
    "status": "ACTIVE"
  }
]
```

**Validations:**
- `jobId` must exist

**Errors:**
- `404 Not Found` - Job does not exist

**Business Rules:**
- None (read-only)

**Data Impacts:**
- Read: `reservations` table (filtered by `job_id`)

**API Endpoint:** `GET /api/jobs/{jobId}/reservations`

---

#### UC2.2: Get Part Availability
**Actor:** Dispatcher, AI Agent  
**Trigger:** User checks stock before reserving

**Inputs:**
- `jobId` (path parameter, required, BIGINT)
- `partId` (path parameter, required, VARCHAR(100))

**Outputs:**
```json
{
  "partId": "FILTER-001",
  "name": "Air Filter",
  "onHandQuantity": 10,
  "availableQuantity": 8
}
```

**Validations:**
- `jobId` must exist
- `partId` must exist

**Errors:**
- `404 Not Found` - Job or part does not exist

**Business Rules:**
- **Available Quantity:** `on_hand_quantity - sum(active reservations)`

**Data Impacts:**
- Read: `parts` table, `reservations` table

**API Endpoint:** `GET /api/jobs/{jobId}/parts/{partId}/availability`

---

#### UC2.3: Reserve Part (Single)
**Actor:** Dispatcher, AI Agent  
**Trigger:** User reserves parts for a job

**Inputs:**
```json
{
  "partId": "FILTER-001",
  "quantity": 2,
  "requestId": "req-123"
}
```

**Outputs:**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "jobId": 1,
  "partId": "FILTER-001",
  "quantity": 2,
  "userId": "dispatcher",
  "requestId": "req-123",
  "createdAt": "2026-12-09T10:00:00Z",
  "status": "ACTIVE"
}
```

**Validations:**
- `jobId` must exist and be SCHEDULED
- `partId` must exist
- `quantity` must be positive whole number (≥ 1)
- `requestId` must not be blank
- Sufficient stock must be available

**Errors:**
- `400 Bad Request` - Invalid quantity, missing requestId, insufficient stock
- `404 Not Found` - Job or part does not exist
- `409 Conflict` - Same requestId with different payload

**Business Rules:**
- **Rule S3:** Only SCHEDULED jobs can have reservations
- **Rule I1:** Quantity must be ≥ 1 (database CHECK constraint)
- **Rule I3:** Sufficient stock required (`available >= quantity`)
- **Rule I4:** Same requestId returns original reservation (idempotency)
- **Rule I5:** Same requestId with different payload returns 409 Conflict
- **Rule I6:** RequestId is required
- **Rule I10:** Reservation critic must approve

**Data Impacts:**
- Read: `jobs`, `parts`, `reservations` (with pessimistic lock on `parts`)
- Write: `reservations` table (insert new reservation)

**API Endpoint:** `POST /api/jobs/{jobId}/reservations`

**✅ Concurrency Protection:** Pessimistic locking on `parts` table prevents overselling

---

#### UC2.4: Reserve Parts (Batch)
**Actor:** AI Agent  
**Trigger:** AI agent reserves multiple parts atomically

**Inputs:**
```json
{
  "lines": [
    {
      "partId": "FILTER-001",
      "quantity": 2,
      "requestId": "req-123"
    },
    {
      "partId": "BELT-002",
      "quantity": 1,
      "requestId": "req-124"
    }
  ]
}
```

**Outputs:**
```json
{
  "results": [
    {
      "partId": "FILTER-001",
      "quantity": 2,
      "availableQuantity": 8,
      "shortQuantity": 0,
      "outcome": "RESERVED",
      "reservationId": "550e8400-e29b-41d4-a716-446655440000"
    },
    {
      "partId": "BELT-002",
      "quantity": 1,
      "availableQuantity": 0,
      "shortQuantity": 1,
      "outcome": "INSUFFICIENT_STOCK",
      "reservationId": null
    }
  ]
}
```

**Validations:**
- `jobId` must exist and be SCHEDULED
- Batch must contain 1-20 lines
- Each line must have `partId`, `quantity`, `requestId`
- `quantity` must be positive whole number (≥ 1)
- `requestId` must be unique within batch

**Errors:**
- `400 Bad Request` - Invalid batch size, missing fields, duplicate requestIds
- `404 Not Found` - Job or part does not exist

**Business Rules:**
- **Rule I7:** Batch must contain 1-20 lines (⚠️ max not enforced)
- **Rule I8:** RequestIds must be unique within batch
- **Rule I9:** Each line must be complete (partId, quantity, requestId)
- **Rule I11:** Batch lines succeed/fail independently (partial success allowed)
- **Deterministic Locking:** Parts locked in alphabetical order (prevents deadlocks)

**Data Impacts:**
- Read: `jobs`, `parts` (with pessimistic locks), `reservations`
- Write: `reservations` table (insert multiple reservations)

**API Endpoint:** `POST /api/jobs/{jobId}/reservations/batch`

**✅ Concurrency Protection:** Deterministic locking order prevents deadlocks

---

### Data Model

**Entities:**
- `Part` (id, name, on_hand_quantity)
- `Reservation` (id, job_id, part_id, quantity, user_id, request_id, created_at, status)
- `ReservationStatus` enum (ACTIVE)

**Relationships:**
- `Reservation.job_id` → `Job.id` (foreign key, not mapped in JPA)
- `Reservation.part_id` → `Part.id` (foreign key, not mapped in JPA)

---

### Artifacts
- `PartsReservationService.java` (service layer)
- `ReservationController.java` (REST API)
- `Part.java`, `Reservation.java`, `ReservationStatus.java` (entities)
- `PartRepository.java`, `ReservationRepository.java` (repositories)
- `ReservationCritic.java`, `RuleBasedReservationCritic.java` (business rules)
- `PartsReservationServiceTest.java` (tests)
- `get_part_stock`, `reserve_part_for_job` (MCP tools)

---

## Feature 3: Chat Interface

### Overview
**Intent:** Conversational interface for reservation requests with AI-generated proposals.

**Status:** ✅ **Active** (frontend + backend wired, fully functional)

**Entry Points:**
- Frontend: `ChatComponent` → `ChatService` → `ChatController`

**Bounded Context:** Customer Engagement Context

---

### Use Cases

#### UC3.1: Chat Turn
**Actor:** Dispatcher  
**Trigger:** User sends a message to the chat interface

**Inputs:**
```json
{
  "message": "Reserve 2 air filters for job 1",
  "context": [
    {
      "role": "user",
      "content": "What parts are available?"
    },
    {
      "role": "assistant",
      "content": "We have 10 air filters in stock."
    }
  ]
}
```

**Outputs:**
```json
{
  "message": "I can reserve 2 air filters for job 1. Would you like to proceed?",
  "result": null,
  "proposal": {
    "requestId": "prop-123",
    "jobId": 1,
    "sku": "FILTER-001",
    "quantity": 2,
    "expiresAt": "2026-12-09T10:10:00Z"
  }
}
```

**Validations:**
- `message` must not be blank
- `context` is optional (last 20 messages)

**Errors:**
- `400 Bad Request` - Missing message
- `500 Internal Server Error` - OpenAI API unavailable

**Business Rules:**
- **Rule C1:** Pending reservations expire after 10 minutes
- Context limited to last 20 messages

**Data Impacts:**
- Read: `jobs`, `parts`, `reservations` (via MCP tools)
- Write: `chat_pending_reservations` table (insert proposal)

**API Endpoint:** `POST /api/chat/turn`

---

#### UC3.2: Confirm Proposal
**Actor:** Dispatcher  
**Trigger:** User confirms a pending reservation proposal

**Inputs:**
```json
{
  "requestId": "prop-123"
}
```

**Outputs:**
```json
{
  "message": "Reserved 2 air filters for job 1.",
  "result": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "jobId": 1,
    "partId": "FILTER-001",
    "quantity": 2,
    "status": "ACTIVE"
  },
  "proposal": null
}
```

**Validations:**
- `requestId` must exist
- Proposal must be PENDING
- Proposal must not be expired

**Errors:**
- `400 Bad Request` - Proposal not found, not pending, or expired
- `500 Internal Server Error` - Reservation failed

**Business Rules:**
- **Rule C2:** Only PENDING, non-expired proposals can be confirmed
- Confirmation calls `PartsReservationService.reserve()` (delegates to Inventory Context)

**Data Impacts:**
- Read: `chat_pending_reservations` table
- Write: `chat_pending_reservations` table (update status to CONFIRMED)
- Write: `reservations` table (via `PartsReservationService`)

**API Endpoint:** `POST /api/chat/proposals/confirm`

---

#### UC3.3: Cancel Proposal
**Actor:** Dispatcher  
**Trigger:** User cancels a pending reservation proposal

**Inputs:**
```json
{
  "requestId": "prop-123"
}
```

**Outputs:**
```json
{
  "message": "Proposal cancelled.",
  "result": null,
  "proposal": null
}
```

**Validations:**
- `requestId` must exist
- Proposal must be PENDING

**Errors:**
- `400 Bad Request` - Proposal not found or not pending

**Business Rules:**
- Only PENDING proposals can be cancelled

**Data Impacts:**
- Read: `chat_pending_reservations` table
- Write: `chat_pending_reservations` table (update status to CANCELED)

**API Endpoint:** `POST /api/chat/proposals/cancel`

---

### Data Model

**Entities:**
- `ChatPendingReservation` (request_id, job_id, sku, quantity, status, expires_at, result_json, created_at)
- `PendingReservationStatus` enum (PENDING, CONFIRMED, CANCELED, EXPIRED, FAILED)

**Relationships:**
- `ChatPendingReservation.job_id` → `Job.id` (no foreign key, weak reference)

---

### Artifacts
- `ChatOrchestrator.java` (service layer)
- `ChatController.java` (REST API)
- `ChatPendingReservation.java`, `PendingReservationStatus.java` (entities)
- `ChatPendingReservationRepository.java` (repository)
- `OpenAiChatClient.java`, `McpStdioClient.java` (integrations)
- `ChatComponent` (Angular UI)
- `ChatService` (Angular HTTP client)

---

## Cross-Feature Business Rules

### Authorization
- **Fixed Identity:** All operations use `dispatcher` identity (no authentication)
- **No Multi-Tenancy:** Single-tenant system (internal-only deployment)

### Idempotency
- **Reservation Idempotency:** Same `requestId` returns original reservation (Rule I4)
- **Payload Consistency:** Same `requestId` with different payload returns 409 Conflict (Rule I5)

### Concurrency
- **Pessimistic Locking:** Parts locked with `SELECT ... FOR UPDATE` (prevents overselling)
- **Deterministic Locking:** Parts locked in alphabetical order (prevents deadlocks)
- **⚠️ Job Booking Race:** No locking on technician (phantom reads possible)

### Data Integrity
- **Database Constraints:** CHECK constraints on quantities, time ordering, foreign keys
- **Application Validation:** Request ID uniqueness, job status, stock availability

---

## API Summary

| Endpoint | Method | Feature | Status |
|----------|--------|---------|--------|
| `/api/technicians` | GET | Feature 1 | ✅ Active |
| `/api/technicians/{id}/jobs` | GET | Feature 1 | ✅ Active |
| `/api/technicians/availability` | GET | Feature 1 | ✅ Active |
| `/api/technicians/{id}/jobs` | POST | Feature 1 | ✅ Active |
| `/api/jobs/{jobId}/reservations` | GET | Feature 2 | ✅ Active |
| `/api/jobs/{jobId}/parts/{partId}/availability` | GET | Feature 2 | ✅ Active |
| `/api/jobs/{jobId}/reservations` | POST | Feature 2 | ✅ Active |
| `/api/jobs/{jobId}/reservations/batch` | POST | Feature 2 | ✅ Active |
| `/api/chat/turn` | POST | Feature 3 | ✅ Active |
| `/api/chat/proposals/confirm` | POST | Feature 3 | ✅ Active |
| `/api/chat/proposals/cancel` | POST | Feature 3 | ✅ Active |

**Total Endpoints:** 11 (all active)

---

## Next Steps

- **Phase 4.3:** Write Acceptance Criteria (per-feature testable acceptance criteria)

---

**Deliverable:** Complete feature catalog with inputs/outputs/validations/errors/business rules  
**Confidence:** High (based on existing specs + code analysis)  
**Feature Count:** 3 features, 11 use cases, 11 API endpoints
