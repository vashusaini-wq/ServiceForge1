# LLD: PartsReservationService

**Module:** PartsReservationService  
**Complexity:** High (concurrency, idempotency, batch operations)

---

## Responsibilities
- Reserve parts for scheduled jobs (single + batch)
- Enforce stock availability constraints
- Prevent overselling via pessimistic locking
- Handle idempotent requests
- Prevent deadlocks in batch operations

---

## APIs

### reserve(jobId, partId, quantity, requestId, userId)
**Returns:** Reservation  
**Throws:** IllegalArgumentException, IllegalStateException

**Logic:**
1. Lock part row (`SELECT ... FOR UPDATE`)
2. Check job status (must be SCHEDULED)
3. Check idempotency (return existing if requestId matches)
4. Check stock availability
5. Create reservation
6. Return reservation

---

### reserveBatch(jobId, lines, userId)
**Returns:** List<BatchReservationResult>  
**Throws:** IllegalArgumentException

**Logic:**
1. Validate batch (1-20 lines, unique requestIds)
2. Sort lines by partId (deterministic locking order)
3. Lock all parts (`SELECT ... FOR UPDATE`)
4. For each line:
   - Check idempotency
   - Check stock availability
   - Create reservation or record shortage
5. Return results (partial success allowed)

---

## Data
- **Reads:** jobs, parts, reservations
- **Writes:** reservations
- **Locks:** parts (pessimistic, deterministic order)

---

## Integrations
- ReservationCritic (business rule validation)
- PartRepository, ReservationRepository, JobRepository

---

## Internal Design
- **Concurrency:** Pessimistic locking prevents overselling
- **Deadlock Prevention:** Alphabetical locking order
- **Idempotency:** requestId uniqueness check
- **Validation:** Critic pattern for business rules
