# Phase 2.2: Identify Aggregate Boundaries

**Status:** ✅ Complete  
**Generated:** 2026-12-09  
**Evidence Source:** `@Transactional` annotations + transaction propagation analysis

---

## Overview

ServiceForge uses **Spring's declarative transaction management** with `@Transactional` annotations. This analysis identifies **transaction boundaries**, **consistency boundaries**, and **aggregate roots** based on actual commit points in the code.

**Methodology:** Searched for `@Transactional` annotations, analyzed transaction scope, and traced data modifications within each transaction.

---

## Transaction Inventory

### 1. Seed Data Initialization

**Location:** `SeedDataInitializer.onApplicationEvent()`  
**Annotation:** `@Transactional`  
**Scope:** Write transaction (default propagation)

**Operations:**
- Inserts 3 technicians
- Inserts 3 parts
- Inserts 2 jobs

**Aggregate:** **Bootstrap Data** (one-time initialization)

**Consistency Boundary:** All seed data must be inserted atomically or rolled back together.

**Evidence:** `SeedDataInitializer.java` line 32

---

### 2. Technician Availability Query (Read-Only)

**Location:** `TechnicianAvailabilityService.getAvailability()`  
**Annotation:** `@Transactional` (write transaction, but no writes performed)  
**Scope:** Read-only semantics (should be `@Transactional(readOnly = true)`)

**Operations:**
- Queries jobs for a technician in a date range
- Calculates available time slots

**Aggregate:** **Technician Schedule** (read-only view)

**Consistency Boundary:** None (read-only, no writes)

**Evidence:** `TechnicianAvailabilityService.java` line 76

**⚠️ Issue:** This method is marked `@Transactional` but performs no writes. Should be `@Transactional(readOnly = true)` for performance.

---

### 3. Job Booking

**Location:** `TechnicianAvailabilityService.bookJob()`  
**Annotation:** `@Transactional`  
**Scope:** Write transaction (default propagation)

**Operations:**
1. Validates time range (start < end)
2. Queries existing jobs for the technician
3. Checks for time conflicts
4. Inserts new job with SCHEDULED status

**Aggregate:** **Job** (aggregate root)

**Consistency Boundary:** A job can only be booked if no time conflicts exist. The conflict check and insert must be atomic.

**Concurrency Risk:** ⚠️ **Phantom read possible** — two concurrent bookings for the same technician at overlapping times could both pass the conflict check and both insert. No pessimistic locking or unique constraint prevents this.

**Evidence:** `TechnicianAvailabilityService.java` lines 78-92

---

### 4. Parts Reservation Queries (Read-Only)

**Location:** `PartsReservationService` (4 methods)  
**Annotation:** `@Transactional(readOnly = true)`  
**Scope:** Read-only transactions

**Methods:**
- `getReservationsForJob(jobId)` — line 54
- `getReservationById(id)` — line 59
- `getPartById(partId)` — line 66
- `getAvailability(partId)` — line 74

**Operations:**
- Query reservations, parts, and availability
- No writes performed

**Aggregate:** **Reservation** and **Part** (read-only views)

**Consistency Boundary:** None (read-only)

**Evidence:** `PartsReservationService.java` lines 54, 59, 66, 74

---

### 5. Single Part Reservation

**Location:** `PartsReservationService.reserve()`  
**Annotation:** `@Transactional`  
**Scope:** Write transaction (default propagation)

**Operations:**
1. Check for existing reservation with same `request_id` (idempotency)
2. Validate job exists and is SCHEDULED
3. Validate quantity > 0 and request_id is not blank
4. **Lock part row** with `SELECT ... FOR UPDATE` (pessimistic lock)
5. Double-check for existing reservation (race condition protection)
6. Calculate available quantity (on_hand - sum of active reservations)
7. Check sufficient stock
8. Call `ReservationCritic.approve()` (business rule validation)
9. Insert new reservation with ACTIVE status

**Aggregate:** **Reservation** (aggregate root)

**Consistency Boundary:** A reservation can only be created if:
- The job is SCHEDULED
- Sufficient stock exists
- The request_id is unique
- The reservation critic approves

All checks and the insert must be atomic.

**Concurrency Protection:**
- ✅ Pessimistic lock on `parts` table prevents overselling
- ✅ Unique constraint on `request_id` prevents duplicate reservations
- ✅ Double-check pattern (check before lock, check after lock) handles races

**Evidence:** `PartsReservationService.java` lines 88-138

---

### 6. Batch Part Reservation

**Location:** `PartsReservationService.reserveBatch()`  
**Annotation:** **Programmatic transaction** via `TransactionTemplate`  
**Scope:** Write transaction with retry logic

**Operations:**
1. Validate batch size (1-20 lines)
2. Validate each line (partId, quantity, requestId)
3. Validate requestId uniqueness within batch
4. **Lock all parts in deterministic order** (sorted by part_id)
5. Check for existing reservations (idempotency)
6. For each line:
   - Check stock availability
   - Call `ReservationCritic.approve()`
   - Insert reservation or record failure
7. Return mixed success/failure results

**Aggregate:** **Batch Reservation** (composite aggregate)

**Consistency Boundary:** All reservations in a batch are processed atomically:
- Either all succeed/fail independently, or the entire batch rolls back
- Partial success is allowed (some lines succeed, some fail)
- Rollback occurs only on infrastructure errors (e.g., duplicate request_id race)

**Concurrency Protection:**
- ✅ Parts locked in deterministic order (prevents deadlocks)
- ✅ Retry logic handles `DataIntegrityViolationException` (request_id race)
- ✅ Within-batch requestId uniqueness validated upfront

**Evidence:** `PartsReservationService.java` lines 140-250

**Transaction Retry Logic:**
```java
try {
    return batchTransaction.execute(status -> reserveBatchInTransaction(jobId, lines));
} catch (DataIntegrityViolationException concurrentRequestId) {
    // Retry once after rollback
    return batchTransaction.execute(status -> reserveBatchInTransaction(jobId, lines));
}
```

---

### 7. Chat Pending Reservation Creation

**Location:** `ChatOrchestrator.createPendingReservation()`  
**Annotation:** `@Transactional`  
**Scope:** Write transaction (default propagation)

**Operations:**
1. Insert `ChatPendingReservation` with PENDING status
2. Set expiration to 10 minutes from creation

**Aggregate:** **ChatPendingReservation** (aggregate root)

**Consistency Boundary:** Pending reservation must be inserted atomically.

**Dead Code Candidate:** ⚠️ This method exists but is not called by any active controller or MCP tool.

**Evidence:** `ChatOrchestrator.java` line 165

---

### 8. Chat Pending Reservation Confirmation

**Location:** `ChatOrchestrator.confirmPendingReservation()`  
**Annotation:** `@Transactional`  
**Scope:** Write transaction (default propagation)

**Operations:**
1. Query `ChatPendingReservation` by request_id
2. Validate status is PENDING and not expired
3. Call `PartsReservationService.reserve()` (nested transaction)
4. Update `ChatPendingReservation` status to CONFIRMED or FAILED
5. Store result JSON

**Aggregate:** **ChatPendingReservation** (aggregate root)

**Consistency Boundary:** Confirmation and status update must be atomic.

**Transaction Propagation:** ⚠️ Calls `reserve()` which is also `@Transactional`. Spring default is `REQUIRED`, so this joins the outer transaction. If `reserve()` fails, the entire confirmation transaction rolls back.

**Dead Code Candidate:** ⚠️ This method exists but is not called by any active controller or MCP tool.

**Evidence:** `ChatOrchestrator.java` line 204

---

## Aggregate Roots Summary

| Aggregate Root | Entities | Transaction Boundaries | Consistency Rules |
|----------------|----------|------------------------|-------------------|
| **Technician** | Technician | Seed data initialization | Immutable after creation |
| **Part** | Part | Seed data initialization, pessimistic locking | Stock cannot go negative |
| **Job** | Job | Job booking | No time conflicts for same technician |
| **Reservation** | Reservation, Part (locked) | Single reservation, batch reservation | Idempotent, sufficient stock, critic approval |
| **ChatPendingReservation** | ChatPendingReservation | Pending creation, confirmation | Expires after 10 minutes |

---

## Transaction Patterns

### 1. Read-Only Transactions
- **Pattern:** `@Transactional(readOnly = true)`
- **Usage:** Availability queries, reservation lookups
- **Benefit:** Optimizes database connection pooling, prevents accidental writes

### 2. Write Transactions with Pessimistic Locking
- **Pattern:** `@Transactional` + `SELECT ... FOR UPDATE`
- **Usage:** Part reservations (single and batch)
- **Benefit:** Prevents overselling, ensures stock consistency

### 3. Programmatic Transactions with Retry
- **Pattern:** `TransactionTemplate.execute()` + catch/retry
- **Usage:** Batch reservations
- **Benefit:** Handles request_id races across batches

### 4. Idempotency Pattern
- **Pattern:** Check for existing record by `request_id` before and after locking
- **Usage:** Single and batch reservations
- **Benefit:** Prevents duplicate submissions, safe retries

---

## Concurrency Issues

### ⚠️ Issue 1: Job Booking Race Condition

**Problem:** Two concurrent bookings for the same technician at overlapping times could both pass the conflict check and both insert.

**Evidence:** `TechnicianAvailabilityService.bookJob()` lines 78-92

**Current Code:**
```java
@Transactional
public Job bookJob(Long technicianId, String customerName, LocalDateTime startTime, LocalDateTime endTime) {
    // ... validation ...
    List<Job> existingJobs = jobs.findByTechnicianIdAndStartTimeBetween(...);
    boolean hasConflict = existingJobs.stream().anyMatch(...);
    if (hasConflict) {
        throw new IllegalStateException("Time conflict");
    }
    return jobs.save(new Job(...)); // ⚠️ Another transaction could insert here
}
```

**Root Cause:** No pessimistic lock on technician or serializable isolation level.

**Mitigation Options:**
1. Add pessimistic lock on technician row
2. Use serializable isolation level
3. Add unique constraint on `(technician_id, start_time, end_time)` (partial solution)
4. Accept the risk (low probability in practice)

**Current Status:** ⚠️ **Unmitigated** (no locking or constraint)

---

### ✅ Issue 2: Part Reservation Race Condition (MITIGATED)

**Problem:** Two concurrent reservations for the same part could both check availability and both reserve, overselling the part.

**Mitigation:** Pessimistic locking with `SELECT ... FOR UPDATE` on `parts` table.

**Evidence:** `PartsReservationService.reserve()` line 103

**Current Code:**
```java
Part part = parts.findByIdForUpdate(partId) // SELECT ... FOR UPDATE
        .orElseThrow(...);
```

**Status:** ✅ **Mitigated** (pessimistic locking prevents overselling)

---

### ✅ Issue 3: Batch Reservation Deadlock (MITIGATED)

**Problem:** Two concurrent batch reservations locking parts in different orders could deadlock.

**Mitigation:** Lock parts in deterministic order (sorted by part_id).

**Evidence:** `PartsReservationService.reserveBatchInTransaction()` lines 182-190

**Current Code:**
```java
List<String> sortedPartIds = lines.stream()
        .map(BatchReservationLineRequest::getPartId)
        .distinct()
        .sorted(Comparator.naturalOrder()) // ✅ Deterministic order
        .toList();
for (String partId : sortedPartIds) {
    Part part = parts.findByIdForUpdate(partId); // Lock in order
    lockedParts.put(partId, part);
}
```

**Status:** ✅ **Mitigated** (deterministic locking order prevents deadlocks)

---

## Transaction Isolation Levels

**Spring Default:** `READ_COMMITTED` (PostgreSQL default)

**Implications:**
- ✅ Dirty reads prevented
- ✅ Non-repeatable reads possible (acceptable for this application)
- ⚠️ Phantom reads possible (job booking race condition)

**No Explicit Isolation Overrides:** All transactions use database default.

---

## Aggregate Design Principles

### 1. Small Aggregates
- Each aggregate root is a single entity (Technician, Part, Job, Reservation)
- No large object graphs loaded into memory
- Reduces transaction scope and lock contention

### 2. Eventual Consistency Between Aggregates
- Reservations reference jobs and parts by ID, not object reference
- No cascading updates or deletes
- Each aggregate can be modified independently

### 3. Pessimistic Locking for Inventory
- Parts use pessimistic locking (correctness over throughput)
- Acceptable for low-to-medium concurrency workloads
- Prevents overselling (critical business rule)

### 4. Idempotency for External Requests
- Reservations use `request_id` as idempotency key
- Safe retries without duplicate charges
- Unique constraint enforces at database level

---

## Missing Patterns

### No Saga Pattern
- No distributed transactions across aggregates
- All operations are single-database transactions

### No Event Sourcing
- No event log of state changes
- Current state stored directly in tables

### No CQRS
- Same entities used for reads and writes
- No separate read models or projections

### No Optimistic Locking
- No `@Version` fields
- Pessimistic locking chosen for inventory correctness

---

## Next Steps

- **Phase 2.3:** Define bounded contexts (business area grouping)
- **Phase 2.4:** Extract business rules (validation logic → business language)
- **Phase 2.5:** Build domain glossary (technical ↔ business terminology)

---

**Deliverable:** Complete transaction boundary analysis with concurrency risk assessment  
**Confidence:** High (all `@Transactional` methods analyzed)  
**Concurrency Risks:** 1 unmitigated (job booking race), 2 mitigated (part reservation, deadlock prevention)
