# Phase 2.4: Extract Business Rules

**Status:** ✅ Complete  
**Generated:** 2026-12-09  
**Evidence Source:** Validation logic + conditional branches + business constraints

---

## Overview

This document translates **code-level validation logic** into **business language**. Each rule is traced to the exact code location that enforces it.

**Methodology:** Searched for `if (...) throw`, `CHECK` constraints, and validation annotations. Translated technical conditions into business statements.

---

## Scheduling Context Rules

### Rule S1: Time Range Validity
**Business Statement:** A job's start time must be before its end time.

**Code Evidence:**
```java
// TechnicianAvailabilityService.java:62-63
if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
    throw new IllegalArgumentException("startTime must be before endTime");
}
```

**Database Evidence:**
```sql
-- V1__create_serviceforge_tables.sql:21
CHECK (start_time < end_time)
```

**Enforcement:** ✅ Application + Database  
**Violation Response:** 400 Bad Request

---

### Rule S2: Job Conflict Detection
**Business Statement:** A technician cannot have overlapping jobs.

**Code Evidence:**
```java
// TechnicianAvailabilityService.java:89-90
if (hasConflict) {
    throw new IllegalStateException(
        "Technician already has a job during the requested time");
}
```

**Enforcement:** ⚠️ Application only (no database constraint)  
**Violation Response:** 500 Internal Server Error (⚠️ should be 409 Conflict)  
**Concurrency Risk:** ⚠️ Race condition possible (see Phase 2.2)

---

### Rule S3: Reservation Eligibility
**Business Statement:** Only SCHEDULED jobs can have parts reserved.

**Code Evidence:**
```java
// PartsReservationService.java:268-269
if (job.getStatus() != JobStatus.SCHEDULED) {
    throw new InvalidReservationRequestException("Reservations require a SCHEDULED job");
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 400 Bad Request

---

## Inventory Context Rules

### Rule I1: Positive Quantity Requirement
**Business Statement:** Part reservations must request at least one unit.

**Code Evidence:**
```java
// PartsReservationService.java:96-97
if (quantity < 1) {
    throw new InvalidReservationRequestException("quantity must be a positive whole number");
}
```

**Database Evidence:**
```sql
-- V1__create_serviceforge_tables.sql:27
CHECK (quantity >= 1)
```

**Enforcement:** ✅ Application + Database  
**Violation Response:** 400 Bad Request

---

### Rule I2: Stock Non-Negativity
**Business Statement:** Part stock levels cannot go below zero.

**Database Evidence:**
```sql
-- V1__create_serviceforge_tables.sql:10
CHECK (on_hand_quantity >= 0)
```

**Enforcement:** ✅ Database only  
**Violation Response:** 500 Internal Server Error (database constraint violation)

**Note:** Application prevents this via availability checks before reservation.

---

### Rule I3: Sufficient Stock Requirement
**Business Statement:** A reservation can only be created if sufficient stock is available.

**Code Evidence:**
```java
// PartsReservationService.java:111-115
if (available < quantity) {
    throw new InsufficientStockException(
        "Part unavailable: requested " + quantity + ", available " + available
            + ", short by " + (quantity - available));
}
```

**Calculation:**
```java
// PartsReservationService.java:80-85
private int availableQuantity(Part part) {
    int reserved = reservations.sumQuantityByPartIdAndStatus(
        part.getId(), ReservationStatus.ACTIVE);
    return part.getOnHandQuantity() - reserved;
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 400 Bad Request with shortage details

---

### Rule I4: Idempotency Enforcement
**Business Statement:** Submitting the same reservation request twice returns the original reservation.

**Code Evidence:**
```java
// PartsReservationService.java:90-93
Reservation existingRequest = reservations.findByRequestId(requestId).orElse(null);
if (existingRequest != null) {
    return existingOrThrow(existingRequest, jobId, partId, quantity);
}
```

**Database Evidence:**
```sql
-- V1__create_serviceforge_tables.sql:31
CONSTRAINT uk_reservations_request_id UNIQUE (request_id)
```

**Enforcement:** ✅ Application + Database  
**Violation Response:** 200 OK (returns existing reservation) or 409 Conflict (payload mismatch)

---

### Rule I5: Idempotency Payload Consistency
**Business Statement:** Resubmitting a request ID with different parameters is rejected.

**Code Evidence:**
```java
// PartsReservationService.java:244-260
private Reservation existingOrThrow(Reservation existing, Long jobId, String partId, int quantity) {
    if (!existing.getJobId().equals(jobId)
            || !existing.getPartId().equals(partId)
            || existing.getQuantity() != quantity) {
        throw new InvalidReservationRequestException(
            "A different reservation already exists with requestId " + existing.getRequestId()
                + "; cannot reuse the same requestId for a different reservation");
    }
    return existing;
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 409 Conflict

---

### Rule I6: Request ID Requirement
**Business Statement:** Every reservation must include a unique request ID.

**Code Evidence:**
```java
// PartsReservationService.java:99-100
if (requestId == null || requestId.isBlank()) {
    throw new InvalidReservationRequestException("requestId is required");
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 400 Bad Request

---

### Rule I7: Batch Size Limit
**Business Statement:** A batch reservation can contain 1 to 20 lines.

**Code Evidence:**
```java
// PartsReservationService.java:153-154
if (lines == null || lines.isEmpty()) {
    throw new InvalidReservationRequestException("At least one reservation line is required");
}
```

**Implicit Limit:** 20 lines (documented in Feature 2 spec, not enforced in code)

**Enforcement:** ⚠️ Application only (minimum), no maximum enforcement  
**Violation Response:** 400 Bad Request (empty batch)

---

### Rule I8: Batch Request ID Uniqueness
**Business Statement:** Request IDs must be unique within a batch.

**Code Evidence:**
```java
// PartsReservationService.java:177-181
long distinctRequestIds = lines.stream()
        .map(BatchReservationLineRequest::getRequestId)
        .distinct()
        .count();
if (distinctRequestIds != lines.size()) {
    throw new InvalidReservationRequestException("requestId must be unique within a batch");
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 400 Bad Request

---

### Rule I9: Batch Line Completeness
**Business Statement:** Each batch line must include part ID, quantity, and request ID.

**Code Evidence:**
```java
// PartsReservationService.java:158-163
if (line == null || line.getPartId() == null || line.getPartId().isBlank()
        || line.getRequestId() == null || line.getRequestId().isBlank()
        || line.getQuantity() == null) {
    throw new InvalidReservationRequestException(
        "Each line requires partId, a positive whole-number quantity, and requestId");
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 400 Bad Request

---

### Rule I10: Reservation Critic Approval
**Business Statement:** All reservations must be approved by the reservation critic.

**Code Evidence:**
```java
// PartsReservationService.java:117-124
final boolean approved;
try {
    approved = reservationCritic.approve(job, part, quantity, DISPATCHER_IDENTITY);
} catch (RuntimeException exception) {
    throw new ReservationCriticUnavailableException(exception);
}
if (!approved) {
    throw new IllegalStateException("Reservation critic rejected the request");
}
```

**Critic Implementation:**
```java
// RuleBasedReservationCritic.java:11-17
public boolean approve(Job job, Part part, int quantity, String userId) {
    return job.getStatus() == JobStatus.SCHEDULED
            && part.getId() != null
            && quantity > 0
            && userId != null
            && !userId.isBlank();
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 500 Internal Server Error (critic rejection) or 503 Service Unavailable (critic unavailable)

---

### Rule I11: Batch Partial Success
**Business Statement:** In a batch reservation, each line succeeds or fails independently.

**Code Evidence:**
```java
// PartsReservationService.java:210-240
for (int index = 0; index < lines.size(); index++) {
    // ... check availability ...
    if (available < quantity) {
        results.add(new ReservationLineResult(
            line.getPartId(), quantity, available, quantity - available,
            "INSUFFICIENT_STOCK", null));
        continue; // ✅ Continue processing other lines
    }
    // ... create reservation ...
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 200 OK with mixed success/failure results

---

## Customer Engagement Context Rules

### Rule C1: Pending Reservation Expiration
**Business Statement:** Pending reservations expire 10 minutes after creation.

**Code Evidence:**
```java
// ChatPendingReservation.java:32-35
public ChatPendingReservation(String requestId, Long jobId, String sku, int quantity) {
    // ...
    Instant now = Instant.now();
    this.createdAt = now;
    this.expiresAt = now.plusSeconds(600); // 10 minutes
}
```

**Enforcement:** ✅ Application only (constructor default)  
**Violation Response:** N/A (expiration checked during confirmation)

---

### Rule C2: Pending Reservation Confirmation Eligibility
**Business Statement:** Only PENDING reservations that have not expired can be confirmed.

**Code Evidence:**
```java
// ChatOrchestrator.java:207-212
if (pending.getStatus() != PendingReservationStatus.PENDING) {
    throw new IllegalStateException("Reservation is not pending");
}
if (pending.getExpiresAt().isBefore(Instant.now())) {
    throw new IllegalStateException("Reservation has expired");
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** 500 Internal Server Error (⚠️ should be 400 Bad Request)

---

## Platform Context Rules

### Rule P1: API Error Standardization
**Business Statement:** All validation errors return a standardized error response.

**Code Evidence:**
```java
// ApiExceptionHandler.java:15-30
@ExceptionHandler(InvalidReservationRequestException.class)
public ResponseEntity<ApiError> handleInvalidReservation(InvalidReservationRequestException ex) {
    return ResponseEntity.badRequest().body(new ApiError(ex.getMessage()));
}

@ExceptionHandler(ResourceNotFoundException.class)
public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(ex.getMessage()));
}
```

**Enforcement:** ✅ Application only  
**Violation Response:** Varies by exception type

---

## Business Rule Summary

| Rule ID | Business Statement | Enforcement | Violation Response |
|---------|-------------------|-------------|-------------------|
| **S1** | Job start time must be before end time | App + DB | 400 Bad Request |
| **S2** | Technician cannot have overlapping jobs | App only | 500 Internal Server Error |
| **S3** | Only SCHEDULED jobs can have reservations | App only | 400 Bad Request |
| **I1** | Reservations must request at least one unit | App + DB | 400 Bad Request |
| **I2** | Part stock cannot go negative | DB only | 500 Internal Server Error |
| **I3** | Reservations require sufficient stock | App only | 400 Bad Request |
| **I4** | Same request ID returns original reservation | App + DB | 200 OK or 409 Conflict |
| **I5** | Request ID with different payload is rejected | App only | 409 Conflict |
| **I6** | Request ID is required | App only | 400 Bad Request |
| **I7** | Batch must contain 1-20 lines | App only | 400 Bad Request |
| **I8** | Request IDs must be unique within batch | App only | 400 Bad Request |
| **I9** | Each batch line must be complete | App only | 400 Bad Request |
| **I10** | Reservations require critic approval | App only | 500 Internal Server Error |
| **I11** | Batch lines succeed/fail independently | App only | 200 OK (mixed results) |
| **C1** | Pending reservations expire after 10 minutes | App only | N/A |
| **C2** | Only PENDING, non-expired reservations can be confirmed | App only | 500 Internal Server Error |
| **P1** | All errors return standardized format | App only | Varies |

---

## Rule Enforcement Patterns

### Application + Database (Strongest)
- **Rules:** S1, I1, I4
- **Benefit:** Defense in depth, prevents invalid data even if application logic bypassed
- **Example:** `CHECK (quantity >= 1)` + application validation

### Application Only (Common)
- **Rules:** S2, S3, I3, I5, I6, I7, I8, I9, I10, I11, C1, C2, P1
- **Benefit:** Flexible, easy to change
- **Risk:** Can be bypassed if database accessed directly

### Database Only (Rare)
- **Rules:** I2
- **Benefit:** Guaranteed enforcement
- **Risk:** Poor error messages, hard to test

---

## Business Rule Violations

### ⚠️ Issue 1: Inconsistent HTTP Status Codes

**Problem:** Some business rule violations return 500 Internal Server Error instead of 4xx client errors.

**Examples:**
- Rule S2 (job conflict) → 500 (should be 409 Conflict)
- Rule I10 (critic rejection) → 500 (should be 403 Forbidden or 400 Bad Request)
- Rule C2 (expired reservation) → 500 (should be 400 Bad Request)

**Recommendation:** Map business rule violations to appropriate 4xx status codes.

---

### ⚠️ Issue 2: Missing Maximum Batch Size Enforcement

**Problem:** Rule I7 documents a 20-line maximum, but code only validates minimum (1 line).

**Current Code:**
```java
if (lines == null || lines.isEmpty()) {
    throw new InvalidReservationRequestException("At least one reservation line is required");
}
// ⚠️ No check for lines.size() > 20
```

**Recommendation:** Add explicit maximum validation:
```java
if (lines.size() > 20) {
    throw new InvalidReservationRequestException("Batch cannot exceed 20 lines");
}
```

---

### ⚠️ Issue 3: Job Conflict Race Condition

**Problem:** Rule S2 (no overlapping jobs) is not enforced atomically (see Phase 2.2).

**Recommendation:** Add pessimistic locking or database constraint.

---

## Business Rule Traceability

### From Code to Business Language

| Code Condition | Business Statement |
|----------------|-------------------|
| `startTime.isBefore(endTime)` | Start time must be before end time |
| `job.getStatus() == JobStatus.SCHEDULED` | Only scheduled jobs can have reservations |
| `available < quantity` | Insufficient stock for reservation |
| `requestId == null \|\| requestId.isBlank()` | Request ID is required |
| `distinctRequestIds != lines.size()` | Request IDs must be unique within batch |
| `pending.getExpiresAt().isBefore(Instant.now())` | Reservation has expired |

---

## Next Steps

- **Phase 2.5:** Build domain glossary (technical ↔ business terminology)

---

**Deliverable:** Complete business rule catalog with code traceability  
**Confidence:** High (all validation logic analyzed)  
**Rule Count:** 17 rules across 4 contexts
