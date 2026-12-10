# LLD: ReservationController

**Module:** ReservationController  
**Complexity:** Medium (REST API, validation, error handling)

---

## Responsibilities
- Expose REST API for parts reservation
- Validate request payloads
- Handle errors with structured ApiError responses
- Enforce HTTP status codes (201, 400, 404, 409)

---

## APIs

### POST /api/jobs/{jobId}/reservations
**Request:** ReservationRequest (partId, quantity, requestId)  
**Response:** 201 Created (Reservation) | 400 Bad Request | 404 Not Found | 409 Conflict

**Logic:**
1. Validate request (non-null fields, quantity > 0)
2. Call PartsReservationService.reserve()
3. Return 201 with reservation
4. Handle errors:
   - IllegalArgumentException → 400
   - EntityNotFoundException → 404
   - IdempotencyConflictException → 409

---

### POST /api/jobs/{jobId}/reservations/batch
**Request:** BatchReservationRequest (lines)  
**Response:** 200 OK (BatchReservationResponse)

**Logic:**
1. Validate batch (1-20 lines, unique requestIds)
2. Call PartsReservationService.reserveBatch()
3. Return 200 with results (partial success allowed)

---

## Data
- **Reads:** None (delegates to service)
- **Writes:** None (delegates to service)

---

## Integrations
- PartsReservationService

---

## Internal Design
- **Error Handling:** @ExceptionHandler for structured ApiError
- **Validation:** @Valid annotations + manual checks
- **Status Codes:** 201 (created), 400 (validation), 404 (not found), 409 (conflict)
