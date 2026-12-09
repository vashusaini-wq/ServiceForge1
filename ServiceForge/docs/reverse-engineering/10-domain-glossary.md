# Phase 2.5: Build Domain Glossary

**Status:** ✅ Complete  
**Generated:** 2026-12-09  
**Evidence Source:** Code identifiers + business documentation + ubiquitous language analysis

---

## Overview

This glossary maps **technical terms** (code identifiers, database columns, API fields) to **business concepts** (domain language, user-facing terminology). It serves as a Rosetta Stone between developers and business stakeholders.

**Methodology:** Extracted terms from code, database schema, API documentation, and feature specs. Grouped by bounded context.

---

## Scheduling Context Glossary

| Technical Term | Business Meaning | Type | Notes |
|----------------|------------------|------|-------|
| `Technician` | Field service worker | Entity | Performs jobs at customer sites |
| `technicians` | Technician roster | Table | Database table |
| `technician_id` | Assigned technician | Foreign Key | Links jobs to technicians |
| `region` | Service area | Field | Geographic territory (e.g., "North", "South") |
| `Job` | Service appointment | Entity | Scheduled work for a customer |
| `jobs` | Job schedule | Table | Database table |
| `job_id` | Job identifier | Primary Key | Unique job number |
| `customer_name` | Customer identifier | Field | Who the job is for (not a full customer entity) |
| `start_time` | Appointment start | Timestamp | When the job begins |
| `end_time` | Appointment end | Timestamp | When the job ends |
| `JobStatus` | Job lifecycle state | Enum | SCHEDULED, COMPLETED, CANCELLED |
| `SCHEDULED` | Pending job | Enum Value | Job is booked but not yet performed |
| `COMPLETED` | Finished job | Enum Value | Job has been performed |
| `CANCELLED` | Aborted job | Enum Value | Job was cancelled before completion |
| `availability` | Open time slots | Calculated | Time periods when a technician is free |
| `conflict` | Overlapping appointment | Validation | Two jobs at the same time for one technician |
| `booking` | Job assignment | Action | Scheduling a job for a technician |
| `TechnicianAvailabilityService` | Scheduling service | Service | Calculates availability and books jobs |
| `TechnicianController` | Scheduling API | Controller | REST endpoints for technician operations |
| `get_technician_availability` | Availability query | MCP Tool | AI agent queries open time slots |

---

## Inventory Context Glossary

| Technical Term | Business Meaning | Type | Notes |
|----------------|------------------|------|-------|
| `Part` | Inventory item | Entity | Physical component used in jobs |
| `parts` | Parts catalog | Table | Database table |
| `part_id` | Part number / SKU | Primary Key | Unique identifier (e.g., "FILTER-001") |
| `sku` | Stock keeping unit | Alias | Same as `part_id` (used in chat context) |
| `name` | Part description | Field | Human-readable name (e.g., "Air Filter") |
| `on_hand_quantity` | Physical stock | Field | Units in warehouse |
| `Reservation` | Parts allocation | Entity | Parts assigned to a specific job |
| `reservations` | Reservation log | Table | Database table |
| `reservation_id` | Reservation identifier | Primary Key | Unique UUID |
| `quantity` | Reserved units | Field | How many units are reserved |
| `user_id` | Requester identity | Field | Who made the reservation (always "dispatcher") |
| `request_id` | Idempotency key | Field | Prevents duplicate submissions |
| `created_at` | Reservation timestamp | Timestamp | When the reservation was created |
| `ReservationStatus` | Reservation state | Enum | ACTIVE (only value currently) |
| `ACTIVE` | Valid reservation | Enum Value | Reservation is in effect |
| `availability` | Available stock | Calculated | `on_hand_quantity - sum(active reservations)` |
| `stock` | Inventory level | Alias | Same as `on_hand_quantity` |
| `overselling` | Negative availability | Violation | Reserving more than available (prevented) |
| `idempotency` | Duplicate prevention | Pattern | Same request_id returns same result |
| `batch reservation` | Multi-line reservation | Action | Reserve multiple parts atomically |
| `line` | Batch item | Concept | One part reservation within a batch |
| `partial success` | Mixed outcomes | Pattern | Some lines succeed, some fail |
| `pessimistic locking` | Row-level lock | Concurrency | `SELECT ... FOR UPDATE` on parts |
| `deterministic order` | Sorted locking | Pattern | Lock parts in alphabetical order (prevents deadlocks) |
| `critic` | Approval service | Service | Validates reservation business rules |
| `ReservationCritic` | Approval interface | Interface | Business rule validator |
| `RuleBasedReservationCritic` | Default validator | Implementation | Checks job status and quantity |
| `PartsReservationService` | Inventory service | Service | Manages reservations and stock |
| `ReservationController` | Reservation API | Controller | REST endpoints for reservations |
| `PartController` | Parts API | Controller | REST endpoints for parts (⚠️ unused) |
| `get_part_stock` | Stock query | MCP Tool | AI agent queries availability |
| `reserve_part_for_job` | Reservation request | MCP Tool | AI agent reserves parts |

---

## Customer Engagement Context Glossary

| Technical Term | Business Meaning | Type | Notes |
|----------------|------------------|------|-------|
| `ChatPendingReservation` | Reservation proposal | Entity | Temporary reservation awaiting confirmation |
| `chat_pending_reservations` | Proposal queue | Table | Database table |
| `PendingReservationStatus` | Proposal state | Enum | PENDING, CONFIRMED, CANCELED, EXPIRED, FAILED |
| `PENDING` | Awaiting confirmation | Enum Value | User has not yet approved |
| `CONFIRMED` | Approved proposal | Enum Value | User confirmed, real reservation created |
| `CANCELED` | Rejected proposal | Enum Value | User declined |
| `EXPIRED` | Timed-out proposal | Enum Value | 10-minute window passed |
| `FAILED` | Unsuccessful proposal | Enum Value | Confirmation attempt failed |
| `expires_at` | Expiration deadline | Timestamp | When the proposal becomes invalid |
| `result_json` | Outcome payload | Field | Serialized reservation result |
| `chat turn` | Conversation exchange | Concept | User message + assistant response |
| `proposal` | AI suggestion | Concept | AI-generated reservation recommendation |
| `confirmation` | User approval | Action | Converting proposal to real reservation |
| `ChatOrchestrator` | Conversation manager | Service | Manages chat flow and proposals |
| `OpenAiChatClient` | AI integration | Service | Calls OpenAI API |
| `McpStdioClient` | Tool integration | Service | Calls MCP server for tool execution |
| `ChatController` | Chat API | Controller | REST endpoints for chat (⚠️ unused) |
| `ChatComponent` | Chat UI | Component | Angular component (⚠️ unused) |
| `ChatService` | Chat HTTP client | Service | Frontend service (⚠️ unused) |

---

## Platform Context Glossary

| Technical Term | Business Meaning | Type | Notes |
|----------------|------------------|------|-------|
| `ApiError` | Error response | DTO | Standardized error format |
| `ApiExceptionHandler` | Error mapper | Controller | Maps exceptions to HTTP status codes |
| `SeedDataInitializer` | Test data loader | Service | Loads fixtures on startup |
| `dispatcher` | System identity | Constant | Fixed user_id for all operations |
| `DISPATCHER_IDENTITY` | System user | Constant | "dispatcher" (hardcoded) |
| `ResponseEntity` | HTTP response | Type | Spring wrapper for status + body |
| `@Transactional` | Transaction boundary | Annotation | Marks atomic operations |
| `@RestController` | REST endpoint | Annotation | Marks HTTP API classes |
| `@Service` | Business logic | Annotation | Marks service layer classes |
| `@Repository` | Data access | Annotation | Marks database layer classes |
| `@Entity` | Domain model | Annotation | Marks JPA entities |

---

## Cross-Context Terms

| Technical Term | Business Meaning | Type | Notes |
|----------------|------------------|------|-------|
| `id` | Unique identifier | Primary Key | Generic term for entity ID |
| `created_at` | Creation timestamp | Timestamp | When the record was created |
| `status` | Lifecycle state | Enum | Generic term for entity state |
| `NOT NULL` | Required field | Constraint | Database constraint |
| `CHECK` | Validation rule | Constraint | Database constraint |
| `UNIQUE` | Uniqueness constraint | Constraint | Database constraint |
| `FOREIGN KEY` | Relationship | Constraint | Database constraint |
| `INDEX` | Query optimization | Constraint | Database index |

---

## Acronyms and Abbreviations

| Acronym | Full Term | Meaning |
|---------|-----------|---------|
| **SKU** | Stock Keeping Unit | Part identifier |
| **UUID** | Universally Unique Identifier | Random 128-bit ID |
| **API** | Application Programming Interface | REST endpoints |
| **REST** | Representational State Transfer | HTTP API style |
| **DTO** | Data Transfer Object | Request/response payload |
| **JPA** | Jakarta Persistence API | ORM framework |
| **ORM** | Object-Relational Mapping | Database abstraction |
| **MCP** | Model Context Protocol | AI agent tool protocol |
| **HTTP** | Hypertext Transfer Protocol | Web protocol |
| **JSON** | JavaScript Object Notation | Data format |
| **DDL** | Data Definition Language | SQL schema commands |
| **FK** | Foreign Key | Database relationship |
| **PK** | Primary Key | Unique identifier |

---

## Business Language → Technical Mapping

| Business Term | Technical Implementation | Location |
|---------------|-------------------------|----------|
| "Book a job" | `TechnicianAvailabilityService.bookJob()` | Service method |
| "Check availability" | `TechnicianAvailabilityService.getAvailability()` | Service method |
| "Reserve parts" | `PartsReservationService.reserve()` | Service method |
| "Check stock" | `PartsReservationService.getAvailability()` | Service method |
| "Batch reservation" | `PartsReservationService.reserveBatch()` | Service method |
| "Approve reservation" | `ReservationCritic.approve()` | Service method |
| "Pending proposal" | `ChatOrchestrator.createPendingReservation()` | Service method |
| "Confirm proposal" | `ChatOrchestrator.confirmPendingReservation()` | Service method |

---

## Technical Jargon → Plain English

| Technical Jargon | Plain English |
|------------------|---------------|
| "Pessimistic locking" | Locking a database row to prevent others from changing it |
| "Idempotency" | Submitting the same request twice gives the same result |
| "Aggregate root" | The main entity in a group of related entities |
| "Bounded context" | A business area with its own language and rules |
| "Transaction boundary" | Where a group of changes are committed or rolled back together |
| "Foreign key" | A field that links to another table's primary key |
| "Unique constraint" | A rule that prevents duplicate values |
| "Check constraint" | A rule that validates field values |
| "Enum" | A fixed set of allowed values |
| "DTO" | A simple object for transferring data between layers |

---

## Domain-Specific Terminology

### Field Service Management Domain

| Term | Definition | ServiceForge Usage |
|------|------------|-------------------|
| **Dispatch** | Assigning jobs to technicians | Implicit (no explicit dispatch entity) |
| **Work Order** | A job to be performed | Called "Job" in ServiceForge |
| **Service Call** | A customer request for service | Not modeled (jobs are pre-scheduled) |
| **Parts Inventory** | Stock of replacement parts | Modeled as `Part` entity |
| **Parts Allocation** | Assigning parts to a job | Modeled as `Reservation` entity |
| **Technician Schedule** | Calendar of jobs | Calculated from `jobs` table |
| **Service Area** | Geographic region | Modeled as `Technician.region` |
| **Customer** | Service recipient | Simplified to `Job.customer_name` (no full entity) |

---

## Naming Conventions

### Database Tables
- **Pattern:** Plural nouns (e.g., `technicians`, `parts`, `jobs`)
- **Exception:** `chat_pending_reservations` (compound noun)

### JPA Entities
- **Pattern:** Singular nouns (e.g., `Technician`, `Part`, `Job`)
- **Convention:** PascalCase

### Database Columns
- **Pattern:** snake_case (e.g., `technician_id`, `on_hand_quantity`)
- **Convention:** Lowercase with underscores

### Java Fields
- **Pattern:** camelCase (e.g., `technicianId`, `onHandQuantity`)
- **Convention:** Matches database column but camelCase

### Enums
- **Pattern:** SCREAMING_SNAKE_CASE (e.g., `SCHEDULED`, `ACTIVE`)
- **Convention:** All caps with underscores

### Services
- **Pattern:** `<Domain><Capability>Service` (e.g., `TechnicianAvailabilityService`)
- **Convention:** Descriptive noun + "Service"

### Controllers
- **Pattern:** `<Entity>Controller` (e.g., `TechnicianController`)
- **Convention:** Entity name + "Controller"

### Repositories
- **Pattern:** `<Entity>Repository` (e.g., `TechnicianRepository`)
- **Convention:** Entity name + "Repository"

---

## Ambiguous Terms

### "Availability"
- **Scheduling Context:** Open time slots for a technician
- **Inventory Context:** Stock minus active reservations
- **Resolution:** Context-dependent, clarify which domain

### "Status"
- **Job:** SCHEDULED, COMPLETED, CANCELLED
- **Reservation:** ACTIVE (only)
- **Pending Reservation:** PENDING, CONFIRMED, CANCELED, EXPIRED, FAILED
- **Resolution:** Always qualify with entity name (e.g., "job status")

### "ID"
- **Technician/Job:** Numeric (BIGINT)
- **Part:** String (VARCHAR, SKU)
- **Reservation:** UUID
- **Resolution:** Type varies by entity, check schema

### "Request"
- **HTTP Request:** Incoming API call
- **Reservation Request:** Idempotency key (`request_id`)
- **Resolution:** Clarify "HTTP request" vs "reservation request"

---

## Deprecated or Unused Terms

| Term | Status | Reason |
|------|--------|--------|
| `MockDataStore` | ⚠️ Removed | Replaced by PostgreSQL + Flyway |
| `InMemoryRepository` | ⚠️ Removed | Replaced by JPA repositories |
| `ChatController` | ⚠️ Unused | Feature incomplete, no active entry points |
| `ChatComponent` | ⚠️ Unused | Feature incomplete, no active entry points |
| `PartController` | ⚠️ Unused | No frontend or MCP integration |
| `JobController` | ⚠️ Unused | May be internal-only, needs verification |

---

## Future Terminology

### Potential Additions (Not Yet Implemented)

| Term | Proposed Meaning | Context |
|------|------------------|---------|
| `Customer` | Full customer entity | Scheduling (currently just a name string) |
| `Invoice` | Billing record | New context (Billing) |
| `Payment` | Payment transaction | New context (Billing) |
| `SLA` | Service level agreement | Scheduling (mentioned in AGENTS.md) |
| `Mobile Dispatch` | Mobile app for technicians | New context (Mobile) |
| `Customer Portal` | Self-service portal | New context (Customer) |
| `Cancellation` | Reservation cancellation | Inventory (reservations are immutable) |
| `Refund` | Parts return | Inventory (no return mechanism) |

---

## Glossary Usage Guidelines

### For Developers
- Use this glossary when writing code comments
- Reference business terms in commit messages
- Map technical exceptions to business language in error messages

### For Business Stakeholders
- Use this glossary when writing feature specs
- Reference technical terms when discussing implementation
- Clarify ambiguous terms by specifying the bounded context

### For Documentation
- Link technical terms to business definitions
- Use consistent terminology across all documents
- Update this glossary when adding new features

---

## Next Steps

**Phase 2 Complete!** All domain analysis deliverables finished:
- ✅ Phase 2.1: Entities extracted
- ✅ Phase 2.2: Aggregate boundaries identified
- ✅ Phase 2.3: Bounded contexts defined
- ✅ Phase 2.4: Business rules extracted
- ✅ Phase 2.5: Domain glossary built

**Next Phase:**
- **Phase 3:** Identify Dead Code (entry points → reachability → candidates → verification)

---

**Deliverable:** Complete domain glossary with technical ↔ business mapping  
**Confidence:** High (all code identifiers and business terms analyzed)  
**Term Count:** 150+ terms across 4 contexts
