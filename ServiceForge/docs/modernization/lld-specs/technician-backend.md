# LLD: Technician Availability Backend (Spring Boot 4)

**Module:** Technician Availability Service  
**Stories:** M-001, M-003  
**Migration Type:** Backend Rewrite

---

## Responsibilities

- List all technicians
- Get technician's jobs
- Calculate available time slots (45-min travel buffer)
- Book jobs with conflict detection

---

## APIs

### GET /api/technicians
**Returns:** List of all technicians  
**Response:** `200 OK` with `List<TechnicianDTO>`

### GET /api/technicians/{id}/jobs
**Returns:** Jobs for specific technician  
**Response:** `200 OK` with `List<JobDTO>` | `404 Not Found`

### GET /api/technicians/availability
**Query Params:** `technicianId`, `startTime`, `endTime`  
**Returns:** Available time slots  
**Response:** `200 OK` with `List<TimeSlotDTO>` | `400 Bad Request` | `404 Not Found`

### POST /api/technicians/{id}/jobs
**Body:** `BookJobRequest` (customerName, startTime, endTime)  
**Returns:** Created job  
**Response:** `201 Created` with `JobDTO` | `400 Bad Request` | `404 Not Found` | `409 Conflict`

---

## Data

**Entities:** `Technician`, `Job` (Hibernate 6.6)  
**DTOs:** `TechnicianDTO`, `JobDTO`, `TimeSlotDTO` (Java 21 records)  
**Repositories:** `TechnicianRepository`, `JobRepository` (Spring Data JPA)

---

## Integrations

- PostgreSQL 16 (via Hibernate 6.6)
- Micrometer Observation API (metrics, traces)

---

## Migration Notes

- **Java 21:** Use virtual threads for I/O operations
- **Spring Boot 4:** Update controller annotations (`@RestController`, `@RequestMapping`)
- **Hibernate 6.6:** Verify lazy loading behavior
- **Observability:** Add `@Observed` to all endpoints
- **Validation:** Use Jakarta Bean Validation 3.1
