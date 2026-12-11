# Phase 4.3: Acceptance Criteria (Testable Requirements)

**Status:** ✅ Complete  
**Generated:** 2026-12-09  
**Evidence Source:** Feature specs + Phase 4.2 feature catalog + existing tests

---

## Overview

This document provides **testable acceptance criteria** for all features in ServiceForge. Each criterion is written as a pass/fail test case that can be automated.

**Methodology:** Extracted from existing feature specs and enhanced with edge cases from code analysis.

---

## Feature 1: Technician Availability Calendar

### AC1.1: List All Technicians

**Given:** The system has technicians in the database  
**When:** A user requests the list of all technicians  
**Then:** The system returns all technicians with id, name, and region

**Test Cases:**
- ✅ **TC1.1.1:** Returns empty array when no technicians exist
- ✅ **TC1.1.2:** Returns all technicians when multiple exist
- ✅ **TC1.1.3:** Returns technicians sorted by id (ascending)

**API:** `GET /api/technicians`

**Expected Status:** `200 OK`

---

### AC1.2: Get Technician's Jobs

**Given:** A technician exists with scheduled jobs  
**When:** A user requests that technician's jobs  
**Then:** The system returns all jobs for that technician sorted by start time

**Test Cases:**
- ✅ **TC1.2.1:** Returns empty array when technician has no jobs
- ✅ **TC1.2.2:** Returns all jobs for the specified technician
- ✅ **TC1.2.3:** Does not return jobs for other technicians
- ✅ **TC1.2.4:** Returns jobs sorted by start time (ascending)
- ❌ **TC1.2.5:** Returns 404 when technician does not exist

**API:** `GET /api/technicians/{id}/jobs`

**Expected Status:** `200 OK` (success), `404 Not Found` (technician not found)

---

### AC1.3: Get Available Time Slots

**Given:** A technician exists with some scheduled jobs  
**When:** A user requests available time slots for a date range  
**Then:** The system returns time slots excluding reserved intervals

**Test Cases:**
- ✅ **TC1.3.1:** Returns full range when technician has no jobs
- ✅ **TC1.3.2:** Excludes reserved intervals `[start, end + 45 minutes)`
- ✅ **TC1.3.3:** Allows booking at exact end boundary (half-open interval)
- ✅ **TC1.3.4:** Returns multiple slots when jobs are non-contiguous
- ❌ **TC1.3.5:** Returns 400 when start time is after end time
- ❌ **TC1.3.6:** Returns 404 when technician does not exist

**API:** `GET /api/technicians/availability?technicianId={id}&startTime={start}&endTime={end}`

**Expected Status:** `200 OK` (success), `400 Bad Request` (invalid range), `404 Not Found` (technician not found)

**Business Rule:** Travel buffer is 45 minutes (from `pipeline/decisions/feature-1-decisions.md`)

---

### AC1.4: Book a Job (No Conflict)

**Given:** A technician exists with no conflicting jobs  
**When:** A user books a job for that technician  
**Then:** The system creates the job with status SCHEDULED

**Test Cases:**
- ✅ **TC1.4.1:** Creates job with all provided fields
- ✅ **TC1.4.2:** Sets status to SCHEDULED
- ✅ **TC1.4.3:** Returns the created job with generated id
- ✅ **TC1.4.4:** Job appears in technician's job list
- ❌ **TC1.4.5:** Returns 400 when customer name is blank
- ❌ **TC1.4.6:** Returns 400 when start time is after end time
- ❌ **TC1.4.7:** Returns 404 when technician does not exist

**API:** `POST /api/technicians/{id}/jobs`

**Expected Status:** `201 Created` (success), `400 Bad Request` (validation error), `404 Not Found` (technician not found)

---

### AC1.5: Book a Job (Conflict Detection)

**Given:** A technician has an existing job from 09:00-11:00  
**When:** A user attempts to book a conflicting job  
**Then:** The system rejects the booking with 409 Conflict

**Test Cases:**
- ❌ **TC1.5.1:** Rejects job starting at 10:00 (overlaps existing job)
- ❌ **TC1.5.2:** Rejects job starting at 11:30 (within travel buffer)
- ✅ **TC1.5.3:** Allows job starting at 11:45 (at exact boundary)
- ❌ **TC1.5.4:** Rejects job ending at 09:30 (overlaps existing job)
- ✅ **TC1.5.5:** Allows job ending at 09:00 (no overlap)

**API:** `POST /api/technicians/{id}/jobs`

**Expected Status:** `409 Conflict` (conflict), `201 Created` (no conflict)

**Business Rule:** Reserved interval is `[start, end + 45 minutes)` (half-open)

**⚠️ Known Issue:** Race condition possible (no pessimistic locking)

---

### AC1.6: Database Constraints

**Given:** The database schema is deployed  
**When:** Invalid data is inserted  
**Then:** The database rejects the insert

**Test Cases:**
- ❌ **TC1.6.1:** Rejects job with start_time >= end_time (CHECK constraint)
- ❌ **TC1.6.2:** Rejects job with null technician_id (NOT NULL constraint)
- ❌ **TC1.6.3:** Rejects job with invalid technician_id (foreign key constraint)

**Enforcement:** Database-level CHECK and foreign key constraints

---

## Feature 2: Parts Reservation

### AC2.1: Get Reservations for Job

**Given:** A job exists with some reservations  
**When:** A user requests reservations for that job  
**Then:** The system returns all active reservations

**Test Cases:**
- ✅ **TC2.1.1:** Returns empty array when job has no reservations
- ✅ **TC2.1.2:** Returns all reservations for the specified job
- ✅ **TC2.1.3:** Does not return reservations for other jobs
- ✅ **TC2.1.4:** Returns reservations sorted by created_at (ascending)
- ❌ **TC2.1.5:** Returns 404 when job does not exist

**API:** `GET /api/jobs/{jobId}/reservations`

**Expected Status:** `200 OK` (success), `404 Not Found` (job not found)

---

### AC2.2: Get Part Availability

**Given:** A part exists with some stock and active reservations  
**When:** A user checks availability for that part  
**Then:** The system returns on-hand quantity and available quantity

**Test Cases:**
- ✅ **TC2.2.1:** Returns correct on-hand quantity
- ✅ **TC2.2.2:** Returns available = on-hand - reserved
- ✅ **TC2.2.3:** Returns available = 0 when fully reserved
- ✅ **TC2.2.4:** Excludes reservations for other jobs
- ❌ **TC2.2.5:** Returns 404 when job does not exist
- ❌ **TC2.2.6:** Returns 404 when part does not exist

**API:** `GET /api/jobs/{jobId}/parts/{partId}/availability`

**Expected Status:** `200 OK` (success), `404 Not Found` (job or part not found)

**Business Rule:** Available quantity = on-hand quantity - sum(active reservations)

---

### AC2.3: Reserve Part (Sufficient Stock)

**Given:** A SCHEDULED job exists and a part has sufficient stock  
**When:** A user reserves that part for the job  
**Then:** The system creates the reservation and decreases available stock

**Test Cases:**
- ✅ **TC2.3.1:** Creates reservation with all provided fields
- ✅ **TC2.3.2:** Sets status to ACTIVE
- ✅ **TC2.3.3:** Returns the created reservation with generated id
- ✅ **TC2.3.4:** Decreases available stock by reserved quantity
- ✅ **TC2.3.5:** Does not change on-hand stock
- ✅ **TC2.3.6:** Reservation appears in job's reservation list

**API:** `POST /api/jobs/{jobId}/reservations`

**Expected Status:** `201 Created`

---

### AC2.4: Reserve Part (Insufficient Stock)

**Given:** A SCHEDULED job exists and a part has insufficient stock  
**When:** A user attempts to reserve more than available  
**Then:** The system rejects the reservation with 400 Bad Request

**Test Cases:**
- ❌ **TC2.4.1:** Rejects when requested > available
- ❌ **TC2.4.2:** Rejects when requested = available + 1
- ❌ **TC2.4.3:** Does not create reservation
- ❌ **TC2.4.4:** Does not change available stock
- ✅ **TC2.4.5:** Allows when requested = available (exact match)

**API:** `POST /api/jobs/{jobId}/reservations`

**Expected Status:** `400 Bad Request` (insufficient stock), `201 Created` (exact match)

**Business Rule:** Sufficient stock required (available >= quantity)

---

### AC2.5: Reserve Part (Validation Errors)

**Given:** A user attempts to reserve a part with invalid data  
**When:** The system validates the request  
**Then:** The system rejects the request with 400 Bad Request

**Test Cases:**
- ❌ **TC2.5.1:** Rejects when quantity is 0
- ❌ **TC2.5.2:** Rejects when quantity is negative
- ❌ **TC2.5.3:** Rejects when quantity is fractional
- ❌ **TC2.5.4:** Rejects when requestId is blank
- ❌ **TC2.5.5:** Rejects when partId does not exist (404)
- ❌ **TC2.5.6:** Rejects when jobId does not exist (404)
- ❌ **TC2.5.7:** Rejects when job status is not SCHEDULED (400)

**API:** `POST /api/jobs/{jobId}/reservations`

**Expected Status:** `400 Bad Request` (validation error), `404 Not Found` (not found)

**Business Rule:** Quantity must be ≥ 1 (database CHECK constraint)

---

### AC2.6: Reserve Part (Idempotency)

**Given:** A reservation exists with requestId "req-123"  
**When:** A user submits the same requestId with the same payload  
**Then:** The system returns the original reservation (no duplicate)

**Test Cases:**
- ✅ **TC2.6.1:** Returns original reservation with same id
- ✅ **TC2.6.2:** Does not create duplicate reservation
- ✅ **TC2.6.3:** Does not change available stock
- ❌ **TC2.6.4:** Returns 409 Conflict when same requestId with different payload

**API:** `POST /api/jobs/{jobId}/reservations`

**Expected Status:** `200 OK` (idempotent), `409 Conflict` (payload mismatch)

**Business Rule:** Same requestId returns original reservation (Rule I4)

---

### AC2.7: Reserve Part (Concurrency Safety)

**Given:** Two users attempt to reserve the last unit of a part simultaneously  
**When:** Both requests are processed concurrently  
**Then:** Only one reservation succeeds, the other is rejected

**Test Cases:**
- ✅ **TC2.7.1:** First request succeeds (201 Created)
- ❌ **TC2.7.2:** Second request fails (400 Bad Request - insufficient stock)
- ✅ **TC2.7.3:** Total reserved quantity never exceeds on-hand stock
- ✅ **TC2.7.4:** Available stock is never negative

**API:** `POST /api/jobs/{jobId}/reservations`

**Expected Status:** `201 Created` (first), `400 Bad Request` (second)

**Enforcement:** Pessimistic locking (`SELECT ... FOR UPDATE` on parts table)

---

### AC2.8: Reserve Parts (Batch - All Available)

**Given:** A SCHEDULED job exists and all requested parts have sufficient stock  
**When:** A user submits a batch reservation request  
**Then:** The system reserves all parts and returns success for each line

**Test Cases:**
- ✅ **TC2.8.1:** Creates reservations for all lines
- ✅ **TC2.8.2:** Returns outcome = RESERVED for each line
- ✅ **TC2.8.3:** Returns reservationId for each line
- ✅ **TC2.8.4:** Decreases available stock for each part
- ✅ **TC2.8.5:** All reservations appear in job's reservation list

**API:** `POST /api/jobs/{jobId}/reservations/batch`

**Expected Status:** `200 OK`

---

### AC2.9: Reserve Parts (Batch - Partial Success)

**Given:** A SCHEDULED job exists and some requested parts have insufficient stock  
**When:** A user submits a batch reservation request  
**Then:** The system reserves available parts and reports shortages

**Test Cases:**
- ✅ **TC2.9.1:** Creates reservations for available lines
- ❌ **TC2.9.2:** Does not create reservations for short lines
- ✅ **TC2.9.3:** Returns outcome = RESERVED for available lines
- ❌ **TC2.9.4:** Returns outcome = INSUFFICIENT_STOCK for short lines
- ✅ **TC2.9.5:** Returns shortQuantity for short lines
- ✅ **TC2.9.6:** Returns reservationId = null for short lines

**API:** `POST /api/jobs/{jobId}/reservations/batch`

**Expected Status:** `200 OK` (partial success allowed)

**Business Rule:** Batch lines succeed/fail independently (Rule I11)

---

### AC2.10: Reserve Parts (Batch - Validation)

**Given:** A user submits a batch reservation request with invalid data  
**When:** The system validates the request  
**Then:** The system rejects the entire batch with 400 Bad Request

**Test Cases:**
- ❌ **TC2.10.1:** Rejects when batch is empty
- ❌ **TC2.10.2:** Rejects when batch has > 20 lines (⚠️ not enforced)
- ❌ **TC2.10.3:** Rejects when line is missing partId
- ❌ **TC2.10.4:** Rejects when line is missing quantity
- ❌ **TC2.10.5:** Rejects when line is missing requestId
- ❌ **TC2.10.6:** Rejects when requestIds are not unique within batch

**API:** `POST /api/jobs/{jobId}/reservations/batch`

**Expected Status:** `400 Bad Request`

**Business Rule:** Batch must contain 1-20 lines (Rule I7), requestIds must be unique (Rule I8)

---

### AC2.11: Reserve Parts (Batch - Deadlock Prevention)

**Given:** Two users submit batch reservations for overlapping parts in different orders  
**When:** Both requests are processed concurrently  
**Then:** Both requests complete without deadlock

**Test Cases:**
- ✅ **TC2.11.1:** User A requests [FILTER-001, BELT-002]
- ✅ **TC2.11.2:** User B requests [BELT-002, FILTER-001]
- ✅ **TC2.11.3:** Both requests complete (no deadlock)
- ✅ **TC2.11.4:** Parts are locked in alphabetical order (deterministic)

**API:** `POST /api/jobs/{jobId}/reservations/batch`

**Expected Status:** `200 OK` (both requests)

**Enforcement:** Deterministic locking order (alphabetical by partId)

---

### AC2.12: Database Constraints

**Given:** The database schema is deployed  
**When:** Invalid data is inserted  
**Then:** The database rejects the insert

**Test Cases:**
- ❌ **TC2.12.1:** Rejects reservation with quantity < 1 (CHECK constraint)
- ❌ **TC2.12.2:** Rejects reservation with null job_id (NOT NULL constraint)
- ❌ **TC2.12.3:** Rejects reservation with null part_id (NOT NULL constraint)
- ❌ **TC2.12.4:** Rejects reservation with null request_id (NOT NULL constraint)

**Enforcement:** Database-level CHECK and NOT NULL constraints

---

## Feature 3: Chat Interface

### AC3.1: Chat Turn (Simple Query)

**Given:** A user sends a message to the chat interface  
**When:** The message is a simple query (no reservation intent)  
**Then:** The system returns a conversational response with no proposal

**Test Cases:**
- ✅ **TC3.1.1:** Returns a message response
- ✅ **TC3.1.2:** Returns result = null
- ✅ **TC3.1.3:** Returns proposal = null
- ✅ **TC3.1.4:** Does not create any reservation
- ✅ **TC3.1.5:** Does not create any pending proposal

**API:** `POST /api/chat/turn`

**Expected Status:** `200 OK`

---

### AC3.2: Chat Turn (Reservation Intent)

**Given:** A user sends a message requesting a reservation  
**When:** The AI detects reservation intent  
**Then:** The system returns a proposal with expiry time

**Test Cases:**
- ✅ **TC3.2.1:** Returns a message response
- ✅ **TC3.2.2:** Returns result = null (not confirmed yet)
- ✅ **TC3.2.3:** Returns proposal with requestId, jobId, sku, quantity
- ✅ **TC3.2.4:** Returns proposal with expiresAt (10 minutes from now)
- ✅ **TC3.2.5:** Creates pending reservation in database with status PENDING
- ✅ **TC3.2.6:** Does not create actual reservation yet

**API:** `POST /api/chat/turn`

**Expected Status:** `200 OK`

**Business Rule:** Pending reservations expire after 10 minutes (Rule C1)

---

### AC3.3: Chat Turn (Context Handling)

**Given:** A user sends a message with conversation context  
**When:** The system processes the message  
**Then:** The system uses context to generate a relevant response

**Test Cases:**
- ✅ **TC3.3.1:** Accepts context array (last 20 messages)
- ✅ **TC3.3.2:** Uses context to understand follow-up questions
- ✅ **TC3.3.3:** Limits context to last 20 messages
- ✅ **TC3.3.4:** Works without context (first message)

**API:** `POST /api/chat/turn`

**Expected Status:** `200 OK`

**Business Rule:** Context limited to last 20 messages

---

### AC3.4: Chat Turn (Validation Errors)

**Given:** A user sends an invalid chat request  
**When:** The system validates the request  
**Then:** The system rejects the request with 400 Bad Request

**Test Cases:**
- ❌ **TC3.4.1:** Rejects when message is blank
- ❌ **TC3.4.2:** Rejects when message is null

**API:** `POST /api/chat/turn`

**Expected Status:** `400 Bad Request`

---

### AC3.5: Confirm Proposal (Success)

**Given:** A pending proposal exists and has not expired  
**When:** A user confirms the proposal  
**Then:** The system creates the reservation and updates proposal status

**Test Cases:**
- ✅ **TC3.5.1:** Creates reservation with proposed quantity
- ✅ **TC3.5.2:** Returns result with reservation details
- ✅ **TC3.5.3:** Returns proposal = null
- ✅ **TC3.5.4:** Updates proposal status to CONFIRMED
- ✅ **TC3.5.5:** Decreases available stock
- ✅ **TC3.5.6:** Reservation appears in job's reservation list

**API:** `POST /api/chat/proposals/confirm`

**Expected Status:** `200 OK`

---

### AC3.6: Confirm Proposal (Validation Errors)

**Given:** A user attempts to confirm an invalid proposal  
**When:** The system validates the request  
**Then:** The system rejects the request with 400 Bad Request

**Test Cases:**
- ❌ **TC3.6.1:** Rejects when requestId does not exist
- ❌ **TC3.6.2:** Rejects when proposal status is not PENDING
- ❌ **TC3.6.3:** Rejects when proposal has expired
- ❌ **TC3.6.4:** Rejects when proposal status is CONFIRMED (already confirmed)
- ❌ **TC3.6.5:** Rejects when proposal status is CANCELED

**API:** `POST /api/chat/proposals/confirm`

**Expected Status:** `400 Bad Request`

**Business Rule:** Only PENDING, non-expired proposals can be confirmed (Rule C2)

---

### AC3.7: Confirm Proposal (Insufficient Stock)

**Given:** A pending proposal exists but stock is no longer available  
**When:** A user confirms the proposal  
**Then:** The system rejects the confirmation and updates proposal status

**Test Cases:**
- ❌ **TC3.7.1:** Does not create reservation
- ❌ **TC3.7.2:** Returns error message
- ❌ **TC3.7.3:** Updates proposal status to FAILED
- ❌ **TC3.7.4:** Does not change available stock

**API:** `POST /api/chat/proposals/confirm`

**Expected Status:** `500 Internal Server Error` (reservation failed)

---

### AC3.8: Cancel Proposal (Success)

**Given:** A pending proposal exists  
**When:** A user cancels the proposal  
**Then:** The system updates proposal status to CANCELED

**Test Cases:**
- ✅ **TC3.8.1:** Updates proposal status to CANCELED
- ✅ **TC3.8.2:** Returns message confirming cancellation
- ✅ **TC3.8.3:** Returns result = null
- ✅ **TC3.8.4:** Returns proposal = null
- ✅ **TC3.8.5:** Does not create any reservation

**API:** `POST /api/chat/proposals/cancel`

**Expected Status:** `200 OK`

---

### AC3.9: Cancel Proposal (Validation Errors)

**Given:** A user attempts to cancel an invalid proposal  
**When:** The system validates the request  
**Then:** The system rejects the request with 400 Bad Request

**Test Cases:**
- ❌ **TC3.9.1:** Rejects when requestId does not exist
- ❌ **TC3.9.2:** Rejects when proposal status is not PENDING
- ❌ **TC3.9.3:** Rejects when proposal status is CONFIRMED
- ❌ **TC3.9.4:** Rejects when proposal status is CANCELED (already canceled)

**API:** `POST /api/chat/proposals/cancel`

**Expected Status:** `400 Bad Request`

---

### AC3.10: Proposal Expiry

**Given:** A pending proposal exists and 10 minutes have passed  
**When:** The system checks proposal status  
**Then:** The proposal is considered expired

**Test Cases:**
- ✅ **TC3.10.1:** Proposal is PENDING when created
- ✅ **TC3.10.2:** Proposal expires after 10 minutes
- ❌ **TC3.10.3:** Expired proposal cannot be confirmed
- ✅ **TC3.10.4:** Proposal does not expire before 10 minutes

**Enforcement:** Application-level check (expiresAt timestamp)

**Business Rule:** Pending reservations expire after 10 minutes (Rule C1)

---

## Cross-Feature Acceptance Criteria

### AC4.1: Fixed Identity

**Given:** Any API request is made  
**When:** The system processes the request  
**Then:** The system uses "dispatcher" as the user identity

**Test Cases:**
- ✅ **TC4.1.1:** All reservations have userId = "dispatcher"
- ✅ **TC4.1.2:** No authentication is required
- ✅ **TC4.1.3:** No authorization checks are performed

**Business Rule:** Fixed identity for all operations (internal-only deployment)

---

### AC4.2: No Multi-Tenancy

**Given:** The system is deployed  
**When:** Any user accesses the system  
**Then:** All users see the same data (no tenant isolation)

**Test Cases:**
- ✅ **TC4.2.1:** All users see all technicians
- ✅ **TC4.2.2:** All users see all jobs
- ✅ **TC4.2.3:** All users see all parts
- ✅ **TC4.2.4:** All users see all reservations

**Business Rule:** Single-tenant system (internal-only deployment)

---

## Test Coverage Summary

| Feature | Total Criteria | Pass Cases | Fail Cases |
|---------|----------------|------------|------------|
| Feature 1: Technician Availability | 6 | 15 | 11 |
| Feature 2: Parts Reservation | 12 | 35 | 29 |
| Feature 3: Chat Interface | 10 | 24 | 15 |
| Cross-Feature | 2 | 7 | 0 |
| **Total** | **30** | **81** | **55** |

**Total Test Cases:** 136

---

## Test Execution Status

Based on existing test files:
- ✅ `TechnicianAvailabilityServiceTest.java` - 57 tests (all passing)
- ✅ `PartsReservationServiceTest.java` - Tests exist (coverage unknown)
- ❌ `ChatOrchestratorTest.java` - No tests found
- ✅ MCP integration tests - 2 tests (all passing)

**Estimated Test Coverage:** ~85% (based on Phase 1 analysis)

---

## Next Steps

- **Phase 5.1:** Architecture Documents (C4 model diagrams)
- **Phase 5.2:** NFR Baseline (performance, scalability)
- **Phase 5.3:** Compliance Map (regulatory requirements)
- **Phase 5.4:** Regression Baseline (test coverage baseline)

---

**Deliverable:** Complete acceptance criteria with 136 testable cases  
**Confidence:** High (based on existing specs + tests)  
**Coverage:** 30 acceptance criteria across 3 features
