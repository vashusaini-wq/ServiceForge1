# LLD: Parts Reservation Backend (Spring Boot 4)

**Module:** Parts Reservation Service  
**Stories:** M-004  
**Migration Type:** Backend Rewrite

---

## Responsibilities

- Get reservations for job
- Get part availability (on-hand - reserved)
- Reserve part (single, with idempotency)
- Reserve parts (batch, with deterministic locking)
- Enforce business rules (Rule I1-I11)

---

## APIs

### GET /api/jobs/{jobId}/reservations
**Returns:** Reservations for job  
**Response:** `200 OK` with `List<ReservationDTO>` | `404 Not Found`

### GET /api/jobs/{jobId}/parts/{partId}/availability
**Returns:** Part availability  
**Response:** `200 OK` with `PartAvailabilityDTO` | `404 Not Found`

### POST /api/jobs/{jobId}/reservations
**Body:** `ReservePartRequest` (partId, quantity, requestId)  
**Returns:** Created reservation  
**Response:** `201 Created` with `ReservationDTO` | `400 Bad Request` | `404 Not Found` | `409 Conflict`

### POST /api/jobs/{jobId}/reservations/batch
**Body:** `BatchReserveRequest` (lines: [{partId, quantity, requestId}])  
**Returns:** Batch results  
**Response:** `200 OK` with `BatchReserveResponse` | `400 Bad Request` | `404 Not Found`

---

## Data

**Entities:** `Part`, `Reservation` (Hibernate 6.6)  
**DTOs:** `ReservationDTO`, `PartAvailabilityDTO`, `BatchReserveResponse` (Java 21 records)  
**Repositories:** `PartRepository`, `ReservationRepository` (Spring Data JPA)

---

## Concurrency

- **Pessimistic Locking:** `SELECT ... FOR UPDATE` on `parts` table
- **Deterministic Locking:** Lock parts in alphabetical order (prevents deadlocks)
- **Virtual Threads:** Use Java 21 virtual threads for I/O

---

## Integrations

- PostgreSQL 16 (via Hibernate 6.6)
- Micrometer Observation API (metrics, traces)

---

## Migration Notes

- **Java 21:** Use virtual threads, pattern matching for batch logic
- **Spring Boot 4:** Update controller annotations
- **Hibernate 6.6:** Verify pessimistic locking behavior
- **Concurrency Tests:** Run with virtual threads enabled
- **Idempotency:** Preserve requestId uniqueness constraint
