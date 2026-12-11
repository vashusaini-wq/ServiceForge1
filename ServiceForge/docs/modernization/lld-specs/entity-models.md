# LLD: Entity Models (Hibernate 6.6)

**Module:** JPA Entities  
**Stories:** M-007  
**Migration Type:** Backend Rewrite

---

## Entities

### Technician
**Table:** `technicians`  
**Fields:** `id` (BIGINT), `name` (VARCHAR), `region` (VARCHAR)  
**Annotations:** `@Entity`, `@Table`, `@Id`, `@GeneratedValue`

### Job
**Table:** `jobs`  
**Fields:** `id` (BIGINT), `technician_id` (BIGINT), `customer_name` (VARCHAR), `start_time` (TIMESTAMP), `end_time` (TIMESTAMP), `status` (VARCHAR)  
**Annotations:** `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Enumerated`  
**Constraints:** CHECK (start_time < end_time)

### Part
**Table:** `parts`  
**Fields:** `id` (VARCHAR), `name` (VARCHAR), `on_hand_quantity` (INT)  
**Annotations:** `@Entity`, `@Table`, `@Id`  
**Constraints:** CHECK (on_hand_quantity >= 0)

### Reservation
**Table:** `reservations`  
**Fields:** `id` (UUID), `job_id` (BIGINT), `part_id` (VARCHAR), `quantity` (INT), `user_id` (VARCHAR), `request_id` (VARCHAR), `created_at` (TIMESTAMP), `status` (VARCHAR)  
**Annotations:** `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Enumerated`  
**Constraints:** CHECK (quantity >= 1), UNIQUE (request_id)

### ChatPendingReservation
**Table:** `chat_pending_reservations`  
**Fields:** `request_id` (VARCHAR), `job_id` (BIGINT), `sku` (VARCHAR), `quantity` (INT), `status` (VARCHAR), `expires_at` (TIMESTAMP), `result_json` (TEXT), `created_at` (TIMESTAMP)  
**Annotations:** `@Entity`, `@Table`, `@Id`

---

## DTOs (Java 21 Records)

```java
public record TechnicianDTO(Long id, String name, String region) {}
public record JobDTO(Long id, Long technicianId, String customerName, LocalDateTime startTime, LocalDateTime endTime, JobStatus status) {}
public record TimeSlotDTO(LocalDateTime start, LocalDateTime end) {}
public record ReservationDTO(UUID id, Long jobId, String partId, int quantity, String userId, String requestId, LocalDateTime createdAt, ReservationStatus status) {}
```

---

## Migration Notes

- **Hibernate 6.6:** Update annotations (`@Column`, `@JoinColumn`)
- **Java 21 Records:** Use records for DTOs (immutable, concise)
- **Lazy Loading:** Verify lazy loading works (no N+1 queries)
- **Database Constraints:** Preserve CHECK, FK, UNIQUE constraints
- **Enums:** Use `@Enumerated(EnumType.STRING)` for enums
