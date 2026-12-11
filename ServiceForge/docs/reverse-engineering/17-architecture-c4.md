# Phase 5.1: Architecture Documents (C4 Model)

**Status:** ✅ Complete  
**Generated:** 2026-12-10  
**Evidence Source:** Code analysis + Phase 1-4 findings

---

## Overview

This document provides **C4 model architecture diagrams** for ServiceForge at four levels of abstraction:
1. **Context** - System in its environment
2. **Container** - High-level technology choices
3. **Component** - Internal structure of containers
4. **Code** - Class-level details (selected areas)

**Methodology:** Extracted from codebase structure, deployment configuration, and Phase 2 bounded contexts.

---

## C4 Level 1: System Context Diagram

```mermaid
graph TB
    subgraph "External Actors"
        Dispatcher[Dispatcher<br/>Internal User]
        AI[AI Agent<br/>Claude/GPT]
    end
    
    subgraph "ServiceForge System"
        SF[ServiceForge<br/>Field Service Management]
    end
    
    subgraph "External Systems"
        OpenAI[OpenAI API<br/>Chat Completions]
    end
    
    Dispatcher -->|"Views calendar,<br/>books jobs,<br/>reserves parts<br/>[HTTPS]"| SF
    AI -->|"Queries availability,<br/>reserves parts<br/>[MCP Protocol]"| SF
    SF -->|"Generates chat responses<br/>[HTTPS/REST]"| OpenAI
    
    style SF fill:#1168bd,stroke:#0b4884,color:#ffffff
    style Dispatcher fill:#08427b,stroke:#052e56,color:#ffffff
    style AI fill:#08427b,stroke:#052e56,color:#ffffff
    style OpenAI fill:#999999,stroke:#6b6b6b,color:#ffffff
```

### System Purpose
**ServiceForge** is an internal Field Service Management platform that enables dispatchers to:
- Schedule technicians for customer jobs
- Reserve parts for scheduled jobs
- Check technician availability and part stock
- Interact via conversational AI interface

### Key Relationships
- **Dispatcher → ServiceForge:** Primary user, accesses via web browser (Angular UI)
- **AI Agent → ServiceForge:** Automated access via MCP protocol for availability queries and reservations
- **ServiceForge → OpenAI:** Delegates chat completions to OpenAI API for conversational interface

### Trust Boundaries
- ❌ **No Authentication:** Internal-only deployment, fixed "dispatcher" identity
- ❌ **No Authorization:** Single-tenant, all users have full access
- ✅ **External API:** OpenAI API key stored in environment variable

---

## C4 Level 2: Container Diagram

```mermaid
graph TB
    subgraph "User Devices"
        Browser[Web Browser<br/>Chrome/Firefox/Edge]
        MCPClient[MCP Client<br/>Claude Desktop/CLI]
    end
    
    subgraph "ServiceForge System"
        subgraph "Frontend Container"
            Angular[Angular SPA<br/>TypeScript<br/>Port 4200]
        end
        
        subgraph "Backend Container"
            SpringBoot[Spring Boot API<br/>Java 17<br/>Port 8080]
        end
        
        subgraph "MCP Container"
            MCPServer[MCP Server<br/>Node.js/TypeScript<br/>stdio]
        end
        
        subgraph "Data Container"
            PostgreSQL[(PostgreSQL<br/>Database<br/>Port 5432)]
        end
    end
    
    subgraph "External Services"
        OpenAI[OpenAI API<br/>gpt-4o]
    end
    
    Browser -->|"HTTP/HTTPS<br/>REST API"| Angular
    Angular -->|"HTTP<br/>REST API<br/>JSON"| SpringBoot
    MCPClient -->|"MCP Protocol<br/>stdio/JSON-RPC"| MCPServer
    MCPServer -->|"HTTP<br/>REST API<br/>JSON"| SpringBoot
    SpringBoot -->|"JDBC<br/>SQL"| PostgreSQL
    SpringBoot -->|"HTTPS<br/>REST API<br/>JSON"| OpenAI
    
    style Angular fill:#1168bd,stroke:#0b4884,color:#ffffff
    style SpringBoot fill:#1168bd,stroke:#0b4884,color:#ffffff
    style MCPServer fill:#1168bd,stroke:#0b4884,color:#ffffff
    style PostgreSQL fill:#1168bd,stroke:#0b4884,color:#ffffff
    style Browser fill:#08427b,stroke:#052e56,color:#ffffff
    style MCPClient fill:#08427b,stroke:#052e56,color:#ffffff
    style OpenAI fill:#999999,stroke:#6b6b6b,color:#ffffff
```

### Container Details

#### 1. Angular SPA (Frontend Container)
- **Technology:** Angular 17.3.0, TypeScript 5.4.2
- **Purpose:** User interface for dispatchers
- **Responsibilities:**
  - Render technician calendar
  - Display chat interface
  - Submit job bookings and part reservations
- **Deployment:** Development server (ng serve), production build (ng build)
- **Port:** 4200 (development)

#### 2. Spring Boot API (Backend Container)
- **Technology:** Java 17, Spring Boot 3.2.5, Spring Data JPA
- **Purpose:** Business logic and data access
- **Responsibilities:**
  - Validate requests
  - Enforce business rules
  - Manage transactions
  - Persist data to PostgreSQL
  - Integrate with OpenAI API
- **Deployment:** Embedded Tomcat (mvn spring-boot:run)
- **Port:** 8080

#### 3. MCP Server (Integration Container)
- **Technology:** Node.js, TypeScript 5.8.3, MCP SDK 1.12.1
- **Purpose:** AI agent integration via Model Context Protocol
- **Responsibilities:**
  - Expose 3 tools: get_technician_availability, get_part_stock, reserve_part_for_job
  - Translate MCP requests to REST API calls
  - Validate tool inputs with Zod schemas
- **Deployment:** stdio process (launched by MCP client)
- **Port:** N/A (stdio communication)

#### 4. PostgreSQL (Data Container)
- **Technology:** PostgreSQL 15 (Docker)
- **Purpose:** Persistent data storage
- **Responsibilities:**
  - Store technicians, jobs, parts, reservations, chat proposals
  - Enforce database constraints (CHECK, UNIQUE, foreign keys)
  - Support pessimistic locking (SELECT ... FOR UPDATE)
- **Deployment:** Docker Compose (development)
- **Port:** 5432

### Data Flow
1. **User Flow:** Browser → Angular → Spring Boot → PostgreSQL
2. **AI Flow:** MCP Client → MCP Server → Spring Boot → PostgreSQL
3. **Chat Flow:** Browser → Angular → Spring Boot → OpenAI API

---

## C4 Level 3: Component Diagram (Backend Container)

```mermaid
graph TB
    subgraph "Spring Boot API Container"
        subgraph "Controller Layer"
            TechCtrl[TechnicianController<br/>@RestController]
            ResvCtrl[ReservationController<br/>@RestController]
            ChatCtrl[ChatController<br/>@RestController]
        end
        
        subgraph "Service Layer"
            TechSvc[TechnicianAvailabilityService<br/>@Service]
            PartSvc[PartsReservationService<br/>@Service]
            ChatOrch[ChatOrchestrator<br/>@Service]
            OpenAIClient[OpenAiChatClient<br/>@Component]
            MCPClient[McpStdioClient<br/>@Component]
        end
        
        subgraph "Repository Layer"
            TechRepo[TechnicianRepository<br/>@Repository]
            JobRepo[JobRepository<br/>@Repository]
            PartRepo[PartRepository<br/>@Repository]
            ResvRepo[ReservationRepository<br/>@Repository]
            ChatRepo[ChatPendingReservationRepository<br/>@Repository]
        end
        
        subgraph "Model Layer"
            Entities[Technician, Job, Part,<br/>Reservation, ChatPendingReservation<br/>@Entity]
        end
        
        subgraph "DTO Layer"
            DTOs[Request/Response DTOs<br/>@Valid]
        end
        
        subgraph "Business Rules"
            Critic[ReservationCritic<br/>Interface + RuleBasedImpl]
        end
    end
    
    TechCtrl -->|uses| TechSvc
    ResvCtrl -->|uses| PartSvc
    ChatCtrl -->|uses| ChatOrch
    
    TechSvc -->|uses| TechRepo
    TechSvc -->|uses| JobRepo
    PartSvc -->|uses| PartRepo
    PartSvc -->|uses| ResvRepo
    PartSvc -->|uses| JobRepo
    PartSvc -->|uses| Critic
    ChatOrch -->|uses| OpenAIClient
    ChatOrch -->|uses| MCPClient
    ChatOrch -->|uses| ChatRepo
    ChatOrch -->|uses| PartSvc
    
    TechRepo -->|manages| Entities
    JobRepo -->|manages| Entities
    PartRepo -->|manages| Entities
    ResvRepo -->|manages| Entities
    ChatRepo -->|manages| Entities
    
    TechCtrl -->|validates| DTOs
    ResvCtrl -->|validates| DTOs
    ChatCtrl -->|validates| DTOs
    
    style TechCtrl fill:#1168bd,stroke:#0b4884,color:#ffffff
    style ResvCtrl fill:#1168bd,stroke:#0b4884,color:#ffffff
    style ChatCtrl fill:#1168bd,stroke:#0b4884,color:#ffffff
    style TechSvc fill:#1168bd,stroke:#0b4884,color:#ffffff
    style PartSvc fill:#1168bd,stroke:#0b4884,color:#ffffff
    style ChatOrch fill:#1168bd,stroke:#0b4884,color:#ffffff
```

### Component Responsibilities

#### Controller Layer (REST API)
- **TechnicianController:** Technician availability, job booking
  - `GET /api/technicians` - List all technicians
  - `GET /api/technicians/{id}/jobs` - Get technician's jobs
  - `GET /api/technicians/availability` - Get available time slots
  - `POST /api/technicians/{id}/jobs` - Book a job

- **ReservationController:** Parts reservation
  - `GET /api/jobs/{jobId}/reservations` - Get reservations for job
  - `GET /api/jobs/{jobId}/parts/{partId}/availability` - Get part availability
  - `POST /api/jobs/{jobId}/reservations` - Reserve part (single)
  - `POST /api/jobs/{jobId}/reservations/batch` - Reserve parts (batch)

- **ChatController:** Conversational interface
  - `POST /api/chat/turn` - Chat turn (query or reservation intent)
  - `POST /api/chat/proposals/confirm` - Confirm pending proposal
  - `POST /api/chat/proposals/cancel` - Cancel pending proposal

#### Service Layer (Business Logic)
- **TechnicianAvailabilityService:** Scheduling logic
  - Check technician availability
  - Detect booking conflicts (⚠️ race condition)
  - Calculate reserved intervals with 45-minute travel buffer

- **PartsReservationService:** Inventory logic
  - Check part availability (on-hand - reserved)
  - Reserve parts with pessimistic locking
  - Enforce idempotency (requestId)
  - Batch reservation with deterministic locking

- **ChatOrchestrator:** Chat coordination
  - Delegate to OpenAI for chat completions
  - Detect reservation intent
  - Create pending proposals
  - Confirm/cancel proposals via PartsReservationService

- **ReservationCritic:** Business rule validation
  - Validate reservation requests (Rule I10)
  - Extensible interface for future rules

#### Repository Layer (Data Access)
- **Spring Data JPA repositories:** CRUD + custom queries
- **Pessimistic Locking:** `@Lock(LockModeType.PESSIMISTIC_WRITE)` on PartRepository
- **Custom Queries:** `@Query` for complex availability checks

#### Model Layer (Domain Entities)
- **5 Entities:** Technician, Job, Part, Reservation, ChatPendingReservation
- **3 Enums:** JobStatus, ReservationStatus, PendingReservationStatus
- **No JPA Relationships:** Denormalized design (foreign keys in DB only)

---

## C4 Level 3: Component Diagram (Frontend Container)

```mermaid
graph TB
    subgraph "Angular SPA Container"
        subgraph "Components"
            AppComp[AppComponent<br/>Root]
            TechComp[TechnicianCalendarComponent<br/>Calendar UI]
            ChatComp[ChatComponent<br/>Chat UI]
        end
        
        subgraph "Services"
            TechSvc[TechnicianService<br/>HTTP Client]
            ChatSvc[ChatService<br/>HTTP Client]
        end
        
        subgraph "Models"
            Models[Technician, Job,<br/>ChatMessage<br/>TypeScript Interfaces]
        end
    end
    
    AppComp -->|renders| TechComp
    AppComp -->|renders| ChatComp
    TechComp -->|uses| TechSvc
    ChatComp -->|uses| ChatSvc
    TechSvc -->|uses| Models
    ChatSvc -->|uses| Models
    
    style AppComp fill:#1168bd,stroke:#0b4884,color:#ffffff
    style TechComp fill:#1168bd,stroke:#0b4884,color:#ffffff
    style ChatComp fill:#1168bd,stroke:#0b4884,color:#ffffff
    style TechSvc fill:#1168bd,stroke:#0b4884,color:#ffffff
    style ChatSvc fill:#1168bd,stroke:#0b4884,color:#ffffff
```

### Component Responsibilities

#### Components (UI)
- **AppComponent:** Root component, renders TechnicianCalendarComponent and ChatComponent
- **TechnicianCalendarComponent:** Displays technician calendar, allows job booking
- **ChatComponent:** Chat interface for conversational reservations

#### Services (HTTP Clients)
- **TechnicianService:** HTTP calls to TechnicianController
- **ChatService:** HTTP calls to ChatController

#### Models (TypeScript Interfaces)
- **Technician, Job, ChatMessage:** Type-safe data structures

---

## C4 Level 4: Code Diagram (Parts Reservation Flow)

```mermaid
sequenceDiagram
    participant Client as MCP Client
    participant MCP as MCP Server
    participant Ctrl as ReservationController
    participant Svc as PartsReservationService
    participant Critic as ReservationCritic
    participant PartRepo as PartRepository
    participant ResvRepo as ReservationRepository
    participant DB as PostgreSQL
    
    Client->>MCP: reserve_part_for_job(jobId, partId, quantity, requestId)
    MCP->>Ctrl: POST /api/jobs/{jobId}/reservations
    Ctrl->>Ctrl: Validate request (@Valid)
    Ctrl->>Svc: reserve(jobId, partId, quantity, requestId)
    
    Svc->>ResvRepo: findByRequestId(requestId)
    ResvRepo->>DB: SELECT * FROM reservations WHERE request_id = ?
    DB-->>ResvRepo: Existing reservation or null
    ResvRepo-->>Svc: Optional<Reservation>
    
    alt Idempotent request (requestId exists)
        Svc-->>Ctrl: Return existing reservation
        Ctrl-->>MCP: 200 OK (existing reservation)
        MCP-->>Client: Reservation result
    else New request
        Svc->>PartRepo: findByIdWithLock(partId)
        PartRepo->>DB: SELECT * FROM parts WHERE id = ? FOR UPDATE
        DB-->>PartRepo: Part (locked)
        PartRepo-->>Svc: Part
        
        Svc->>Svc: Calculate available = onHand - reserved
        
        alt Insufficient stock
            Svc-->>Ctrl: Throw InsufficientStockException
            Ctrl-->>MCP: 400 Bad Request
            MCP-->>Client: Error: Insufficient stock
        else Sufficient stock
            Svc->>Critic: approve(request)
            Critic-->>Svc: Approved
            
            Svc->>ResvRepo: save(reservation)
            ResvRepo->>DB: INSERT INTO reservations (...)
            DB-->>ResvRepo: Reservation (persisted)
            ResvRepo-->>Svc: Reservation
            
            Svc-->>Ctrl: Reservation
            Ctrl-->>MCP: 201 Created
            MCP-->>Client: Reservation result
        end
    end
```

### Key Design Patterns

#### 1. Pessimistic Locking (Concurrency Control)
```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT p FROM Part p WHERE p.id = :id")
Optional<Part> findByIdWithLock(@Param("id") String id);
```
- **Purpose:** Prevent overselling (race condition)
- **Scope:** Single part reservation
- **Trade-off:** Reduced concurrency, increased safety

#### 2. Idempotency (Duplicate Prevention)
```java
Optional<Reservation> existing = reservationRepository.findByRequestId(requestId);
if (existing.isPresent()) {
    return existing.get(); // Return original reservation
}
```
- **Purpose:** Same requestId returns original reservation
- **Enforcement:** Application-level check + database UNIQUE constraint
- **Trade-off:** Requires client to generate unique requestId

#### 3. Deterministic Locking (Deadlock Prevention)
```java
List<String> sortedPartIds = request.getLines().stream()
    .map(ReservationLineRequest::getPartId)
    .sorted() // Alphabetical order
    .collect(Collectors.toList());
```
- **Purpose:** Prevent deadlocks in batch reservations
- **Scope:** Batch reservation only
- **Trade-off:** Slightly slower (sorting overhead)

#### 4. Strategy Pattern (Business Rules)
```java
public interface ReservationCritic {
    void approve(ReservationRequest request);
}

@Component
public class RuleBasedReservationCritic implements ReservationCritic {
    @Override
    public void approve(ReservationRequest request) {
        // Rule I10: Validate reservation
    }
}
```
- **Purpose:** Extensible business rule validation
- **Scope:** All reservations
- **Trade-off:** Additional abstraction layer

---

## Deployment Architecture

### Development Environment

```mermaid
graph TB
    subgraph "Developer Machine"
        subgraph "Frontend Process"
            AngularDev[ng serve<br/>Port 4200]
        end
        
        subgraph "Backend Process"
            SpringBootDev[mvn spring-boot:run<br/>Port 8080]
        end
        
        subgraph "MCP Process"
            MCPDev[npm start<br/>stdio]
        end
        
        subgraph "Docker Container"
            PostgreSQLDev[PostgreSQL<br/>Port 5432]
        end
    end
    
    AngularDev -->|HTTP| SpringBootDev
    MCPDev -->|HTTP| SpringBootDev
    SpringBootDev -->|JDBC| PostgreSQLDev
    
    style AngularDev fill:#1168bd,stroke:#0b4884,color:#ffffff
    style SpringBootDev fill:#1168bd,stroke:#0b4884,color:#ffffff
    style MCPDev fill:#1168bd,stroke:#0b4884,color:#ffffff
    style PostgreSQLDev fill:#1168bd,stroke:#0b4884,color:#ffffff
```

**Commands:**
```bash
# Start PostgreSQL
docker compose up -d postgres

# Start Backend (from /backend)
mvn spring-boot:run

# Start Frontend (from /frontend)
npm install
npm start

# Start MCP Server (from /mcp-server)
npm install
npm start
```

### Production Environment (Not Documented)
⚠️ **No production deployment model documented** - This is a gap identified in Phase 1.

**Recommendations:**
- Containerize all services (Docker)
- Use orchestration (Kubernetes, Docker Swarm)
- Add reverse proxy (Nginx)
- Add CI/CD pipeline (GitHub Actions)
- Add monitoring (Prometheus, Grafana)

---

## Technology Stack Summary

| Layer | Technology | Version | Purpose |
|-------|-----------|---------|---------|
| **Frontend** | Angular | 17.3.0 | UI framework |
| | TypeScript | 5.4.2 | Type-safe JavaScript |
| | RxJS | 7.8.0 | Reactive programming |
| **Backend** | Java | 17 | Programming language |
| | Spring Boot | 3.2.5 | Application framework |
| | Spring Data JPA | 3.2.5 | Data access |
| | Hibernate | 6.4.4 | ORM |
| | Flyway | 10.10.0 | Database migrations |
| **MCP** | Node.js | 20+ | Runtime |
| | TypeScript | 5.8.3 | Type-safe JavaScript |
| | MCP SDK | 1.12.1 | Protocol implementation |
| | Zod | 4.6.7 | Schema validation |
| **Database** | PostgreSQL | 15 | Relational database |
| **Build** | Maven | 3.9+ | Backend build |
| | npm | 10+ | Frontend/MCP build |
| **Testing** | JUnit | 5.10.2 | Backend tests |
| | Mockito | 5.11.0 | Mocking framework |
| | H2 | 2.2.224 | In-memory test DB |

---

## Architecture Characteristics

### Strengths ✅
- **Layered Architecture:** Clear separation of concerns (Controller → Service → Repository → Entity)
- **Bounded Contexts:** 4 well-defined contexts (Scheduling, Inventory, Engagement, Platform)
- **Concurrency Safety:** Pessimistic locking prevents overselling
- **Idempotency:** RequestId prevents duplicate reservations
- **Type Safety:** Java + TypeScript throughout
- **Database Migrations:** Flyway versioned migrations
- **Test Coverage:** 85% backend test ratio

### Weaknesses ⚠️
- **No Authentication:** Fixed "dispatcher" identity (acceptable for internal-only)
- **Race Condition:** Job booking has no pessimistic locking
- **No API Versioning:** Breaking changes will impact clients
- **No Production Deployment:** Unclear how to deploy
- **No Monitoring:** No observability stack
- **Denormalized Entities:** No JPA relationships (intentional design choice)

### Trade-offs
- **Pessimistic Locking vs. Concurrency:** Safety over throughput
- **Denormalized Entities vs. Referential Integrity:** Simplicity over consistency
- **No Authentication vs. Security:** Internal-only deployment assumption
- **Batch Partial Success vs. Atomicity:** Flexibility over all-or-nothing

---

## Architecture Decision Records (ADRs)

### ADR-1: Layered Architecture
**Decision:** Use layered architecture (Controller → Service → Repository → Entity)  
**Rationale:** Clear separation of concerns, testability, maintainability  
**Trade-off:** More boilerplate, but better structure  
**Status:** ✅ Implemented

### ADR-2: Pessimistic Locking for Parts
**Decision:** Use `SELECT ... FOR UPDATE` for part reservations  
**Rationale:** Prevent overselling (race condition)  
**Trade-off:** Reduced concurrency, but guaranteed consistency  
**Status:** ✅ Implemented

### ADR-3: Denormalized JPA Entities
**Decision:** No JPA relationships (@OneToMany, @ManyToOne)  
**Rationale:** Simplify queries, avoid lazy loading issues  
**Trade-off:** Manual foreign key management, no cascading  
**Status:** ✅ Implemented

### ADR-4: Fixed Identity (No Authentication)
**Decision:** All operations use "dispatcher" identity  
**Rationale:** Internal-only deployment, single-tenant  
**Trade-off:** Cannot support multi-tenancy or external access  
**Status:** ✅ Implemented

### ADR-5: Batch Partial Success
**Decision:** Batch reservations succeed/fail independently  
**Rationale:** Flexibility (reserve available parts, report shortages)  
**Trade-off:** No all-or-nothing atomicity  
**Status:** ✅ Implemented

### ADR-6: Deterministic Locking Order
**Decision:** Lock parts in alphabetical order (batch reservations)  
**Rationale:** Prevent deadlocks  
**Trade-off:** Sorting overhead  
**Status:** ✅ Implemented

---

## Next Steps

- **Phase 5.2:** NFR Baseline (performance, scalability)
- **Phase 5.3:** Compliance Map (regulatory requirements)
- **Phase 5.4:** Regression Baseline (test coverage baseline)

---

**Deliverable:** Complete C4 architecture documentation with diagrams  
**Confidence:** High (based on code analysis + Phase 2 bounded contexts)  
**Diagram Count:** 6 diagrams (1 context, 1 container, 2 component, 1 code, 1 deployment)
