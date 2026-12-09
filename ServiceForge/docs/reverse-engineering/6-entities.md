# Phase 2.1: Extract Entities

**Status:** ✅ Complete  
**Generated:** 2026-12-09  
**Evidence Source:** Flyway DDL scripts + JPA entity mappings

---

## Overview

ServiceForge has **5 database tables** mapped to **5 JPA entities** plus **3 enum types**. All entities follow a package-by-layer structure with immutable construction and minimal setters.

---

## Entity Catalog

### 1. Technician

**Purpose:** Field service technicians who perform jobs

| Field | Type | Constraints | Default | Nullable | Notes |
|-------|------|-------------|---------|----------|-------|
| `id` | `BIGINT` | PRIMARY KEY | - | NO | Manual ID assignment |
| `name` | `VARCHAR(255)` | NOT NULL | - | NO | Technician full name |
| `region` | `VARCHAR(255)` | NOT NULL | - | NO | Geographic service area |

**JPA Mapping:**
- Entity: `com.serviceforge.model.Technician`
- Table: `technicians`
- ID Strategy: Manual assignment (no `@GeneratedValue`)
- Relationships: None (denormalized design)

**Evidence:**
- DDL: `V1__create_serviceforge_tables.sql` lines 1-5
- Entity: `Technician.java` lines 1-48

---

### 2. Part

**Purpose:** Inventory items that can be reserved for jobs

| Field | Type | Constraints | Default | Nullable | Notes |
|-------|------|-------------|---------|----------|-------|
| `id` | `VARCHAR(100)` | PRIMARY KEY | - | NO | SKU or part number |
| `name` | `VARCHAR(255)` | NOT NULL | - | NO | Human-readable part name |
| `on_hand_quantity` | `INTEGER` | NOT NULL, CHECK >= 0 | - | NO | Current stock level |

**JPA Mapping:**
- Entity: `com.serviceforge.model.Part`
- Table: `parts`
- ID Strategy: Manual string ID (SKU)
- Relationships: None (denormalized design)
- Concurrency: Pessimistic locking via `PartRepository.findByIdForUpdate()`

**Business Rules:**
- Stock cannot go negative (database CHECK constraint)
- Reservations decrement available quantity (calculated, not stored)

**Evidence:**
- DDL: `V1__create_serviceforge_tables.sql` lines 7-11
- Entity: `Part.java` lines 1-38

---

### 3. Job

**Purpose:** Service appointments assigned to technicians

| Field | Type | Constraints | Default | Nullable | Notes |
|-------|------|-------------|---------|----------|-------|
| `id` | `BIGINT` | PRIMARY KEY, IDENTITY | Generated | NO | Auto-increment |
| `technician_id` | `BIGINT` | NOT NULL, FK → technicians(id) | - | NO | Assigned technician |
| `customer_name` | `VARCHAR(255)` | NOT NULL | - | NO | Customer identifier |
| `start_time` | `TIMESTAMP` | NOT NULL, CHECK < end_time | - | NO | Job start (no timezone) |
| `end_time` | `TIMESTAMP` | NOT NULL, CHECK > start_time | - | NO | Job end (no timezone) |
| `status` | `VARCHAR(32)` | NOT NULL | - | NO | Enum: SCHEDULED, COMPLETED, CANCELLED |

**JPA Mapping:**
- Entity: `com.serviceforge.model.Job`
- Table: `jobs`
- ID Strategy: `IDENTITY` (database auto-increment)
- Relationships: Foreign key to `technicians` (not mapped in JPA)
- Enum: `JobStatus` (STRING mapping)

**Indexes:**
- `idx_jobs_technician_id` on `technician_id` (for availability queries)

**Business Rules:**
- Start time must be before end time (database CHECK constraint)
- Only SCHEDULED jobs can have new reservations (application rule)
- Status transitions not enforced at database level

**Evidence:**
- DDL: `V1__create_serviceforge_tables.sql` lines 13-22
- Entity: `Job.java` lines 1-72
- Enum: `JobStatus.java` lines 1-5

---

### 4. Reservation

**Purpose:** Parts allocated to specific jobs (Feature 2)

| Field | Type | Constraints | Default | Nullable | Notes |
|-------|------|-------------|---------|----------|-------|
| `id` | `UUID` | PRIMARY KEY | - | NO | Random UUID |
| `job_id` | `BIGINT` | NOT NULL, FK → jobs(id) | - | NO | Associated job |
| `part_id` | `VARCHAR(100)` | NOT NULL, FK → parts(id) | - | NO | Reserved part |
| `quantity` | `INTEGER` | NOT NULL, CHECK >= 1 | - | NO | Reserved quantity |
| `user_id` | `VARCHAR(255)` | NOT NULL | - | NO | Who made the reservation |
| `request_id` | `VARCHAR(255)` | NOT NULL, UNIQUE | - | NO | Idempotency key |
| `created_at` | `TIMESTAMP WITH TIME ZONE` | NOT NULL | - | NO | Reservation timestamp |
| `status` | `VARCHAR(32)` | NOT NULL | - | NO | Enum: ACTIVE (only value) |

**JPA Mapping:**
- Entity: `com.serviceforge.model.Reservation`
- Table: `reservations`
- ID Strategy: Manual UUID assignment
- Relationships: Foreign keys to `jobs` and `parts` (not mapped in JPA)
- Enum: `ReservationStatus` (STRING mapping, single value)

**Indexes:**
- `idx_reservations_part_status` on `(part_id, status)` (for availability queries)
- `idx_reservations_job_id` on `job_id` (for job-level queries)

**Unique Constraints:**
- `uk_reservations_request_id` on `request_id` (idempotency enforcement)

**Business Rules:**
- Quantity must be positive (database CHECK constraint)
- Request ID must be unique across all reservations (prevents duplicate submissions)
- Same request ID with different payload returns 409 Conflict (application rule)
- Reservations are immutable once created (no updates or deletes)

**Evidence:**
- DDL: `V1__create_serviceforge_tables.sql` lines 24-35
- Entity: `Reservation.java` lines 1-78
- Enum: `ReservationStatus.java` lines 1-3

---

### 5. ChatPendingReservation

**Purpose:** Temporary reservation proposals from chat interface (Feature 3 - incomplete)

| Field | Type | Constraints | Default | Nullable | Notes |
|-------|------|-------------|---------|----------|-------|
| `request_id` | `VARCHAR(255)` | PRIMARY KEY | - | NO | Idempotency key |
| `job_id` | `BIGINT` | NOT NULL | - | NO | Target job (no FK) |
| `sku` | `VARCHAR(100)` | NOT NULL | - | NO | Part SKU (no FK) |
| `quantity` | `INTEGER` | NOT NULL, CHECK >= 1 | - | NO | Requested quantity |
| `status` | `VARCHAR(32)` | NOT NULL | - | NO | Enum: PENDING, CONFIRMED, CANCELED, EXPIRED, FAILED |
| `expires_at` | `TIMESTAMP WITH TIME ZONE` | NOT NULL | `created_at + 600s` | NO | 10-minute expiration |
| `result_json` | `TEXT` | - | - | YES | Serialized result payload |
| `created_at` | `TIMESTAMP WITH TIME ZONE` | NOT NULL | - | NO | Creation timestamp |

**JPA Mapping:**
- Entity: `com.serviceforge.model.ChatPendingReservation`
- Table: `chat_pending_reservations`
- ID Strategy: Manual string ID (request_id)
- Relationships: None (no foreign keys)
- Enum: `PendingReservationStatus` (STRING mapping)

**Indexes:**
- `idx_chat_pending_reservations_status_expires` on `(status, expires_at)` (for cleanup queries)

**Business Rules:**
- Expires 10 minutes after creation (constructor default)
- Status transitions: PENDING → CONFIRMED/CANCELED/EXPIRED/FAILED
- Result JSON stores the final reservation outcome

**Dead Code Candidate:** ⚠️ This table and entity are not referenced by any active controller or MCP tool. The `ChatController` and `ChatOrchestrator` exist but may be incomplete.

**Evidence:**
- DDL: `V3__add_chat_pending_reservations.sql` lines 1-10
- Entity: `ChatPendingReservation.java` lines 1-52
- Enum: `PendingReservationStatus.java` lines 1-7

---

## Enum Types

### JobStatus

**Values:** `SCHEDULED`, `COMPLETED`, `CANCELLED`

**Usage:** Job lifecycle state

**Evidence:** `JobStatus.java` lines 1-5

---

### ReservationStatus

**Values:** `ACTIVE` (only)

**Usage:** Reservation state (currently single-state, may expand)

**Evidence:** `ReservationStatus.java` lines 1-3

---

### PendingReservationStatus

**Values:** `PENDING`, `CONFIRMED`, `CANCELED`, `EXPIRED`, `FAILED`

**Usage:** Chat reservation proposal lifecycle

**Evidence:** `PendingReservationStatus.java` lines 1-7

---

## Entity Relationships (Logical)

```
Technician (1) ──< (N) Job
Job (1) ──< (N) Reservation
Part (1) ──< (N) Reservation
Job (1) ──< (N) ChatPendingReservation [NOT ENFORCED]
Part (1) ──< (N) ChatPendingReservation [NOT ENFORCED]
```

**Note:** Foreign keys exist in the database but are **not mapped in JPA entities**. All relationships are navigated via repository queries, not object references.

---

## Design Patterns

### 1. Denormalized Design
- No JPA `@ManyToOne` or `@OneToMany` relationships
- All queries use repository methods with explicit IDs
- Prevents lazy-loading issues and N+1 queries

### 2. Immutable Entities
- All fields set via constructor
- Minimal setters (only for mutable state like `status`)
- Prevents accidental modification

### 3. Manual ID Assignment
- `Technician` and `Part` use manual IDs (business keys)
- `Reservation` uses random UUIDs (prevents ID guessing)
- `Job` uses database IDENTITY (auto-increment)

### 4. Idempotency Keys
- `Reservation.request_id` enforces idempotent reservations
- `ChatPendingReservation.request_id` enforces idempotent proposals
- Unique constraints prevent duplicate submissions

---

## Data Integrity

### Database-Level Constraints
- ✅ NOT NULL on all required fields
- ✅ CHECK constraints on quantities (>= 0 or >= 1)
- ✅ CHECK constraint on job time ordering (start < end)
- ✅ UNIQUE constraint on reservation request_id
- ✅ Foreign keys on job.technician_id, reservation.job_id, reservation.part_id

### Application-Level Validation
- ✅ Request ID uniqueness checked before and after locking (double-check pattern)
- ✅ Job status validation (only SCHEDULED jobs can have reservations)
- ✅ Pessimistic locking on parts (prevents overselling)
- ✅ Reservation critic approval (business rule enforcement)

---

## Concurrency Strategy

### Pessimistic Locking
- `PartRepository.findByIdForUpdate()` uses `SELECT ... FOR UPDATE`
- Locks acquired in deterministic part-ID order (prevents deadlocks)
- Batch reservations lock all parts upfront before processing

### Optimistic Locking
- **Not used** (no `@Version` fields)
- Pessimistic locking chosen for inventory correctness

### Idempotency
- Duplicate request IDs return existing reservation (same payload)
- Duplicate request IDs with different payload return 409 Conflict
- Prevents double-charging and duplicate inventory allocation

---

## Missing Features

### No Soft Deletes
- No `deleted_at` or `is_deleted` fields
- Reservations are immutable (no cancellation mechanism)

### No Audit Trail
- No `updated_at` fields (except implicit via `created_at`)
- No audit log table for state changes

### No Versioning
- No `@Version` fields for optimistic locking
- No historical snapshots of entity state

### No Composite Keys
- All tables use single-column primary keys
- No natural composite keys (e.g., job_id + part_id)

---

## Next Steps

- **Phase 2.2:** Identify aggregate boundaries (transaction analysis)
- **Phase 2.3:** Define bounded contexts (business area grouping)
- **Phase 2.4:** Extract business rules (validation logic → business language)
- **Phase 2.5:** Build domain glossary (technical ↔ business terminology)

---

**Deliverable:** Complete entity catalog with DDL-to-JPA traceability  
**Confidence:** High (all entities verified against DDL and JPA mappings)  
**Dead Code:** ChatPendingReservation entity may be unused (needs verification in Phase 3)
