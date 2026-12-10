# C4 Model - Target State Architecture

**Status:** 🔄 Draft (Awaiting Approval)  
**Generated:** 2026-12-10  
**Migration:** Java 17 → Java 21, Spring Boot 3 → Spring Boot 4, Angular → React

---

## Overview

This document describes the **target state architecture** for ServiceForge after stack migration using the C4 model (Context, Containers, Components). Each diagram includes traceability to legacy components from E1 baseline.

---

## Level 1: System Context Diagram

### Diagram

```mermaid
C4Context
    title System Context - ServiceForge (Target State)

    Person(dispatcher, "Dispatcher", "Schedules technicians and reserves parts")
    Person(ai_agent, "AI Agent", "Automates scheduling via MCP")
    
    System(serviceforge, "ServiceForge", "Field Service Management Platform<br/>(Java 21 + Spring Boot 4 + React)")
    
    System_Ext(openai, "OpenAI API", "GPT-4 for chat interface")
    SystemDb(postgres, "PostgreSQL 16", "Relational database")
    
    Rel(dispatcher, serviceforge, "Uses", "HTTPS")
    Rel(ai_agent, serviceforge, "Automates", "MCP stdio")
    Rel(serviceforge, openai, "Calls", "HTTPS/REST")
    Rel(serviceforge, postgres, "Reads/Writes", "JDBC")
```

### Actors

| Actor | Description | Changes from E1 |
|-------|-------------|-----------------|
| **Dispatcher** | Human user who schedules technicians and reserves parts | No change |
| **AI Agent** | Automated agent using MCP tools | No change |

### External Systems

| System | Description | Changes from E1 |
|--------|-------------|-----------------|
| **OpenAI API** | GPT-4 for chat interface | No change |
| **PostgreSQL 16** | Relational database | Upgraded from PostgreSQL 15 |

### Interactions

| From | To | Protocol | Changes from E1 |
|------|----|---------|-----------------| 
| Dispatcher | ServiceForge | HTTPS | Added HTTPS (was HTTP) |
| AI Agent | ServiceForge | MCP stdio | No change |
| ServiceForge | OpenAI API | HTTPS/REST | No change |
| ServiceForge | PostgreSQL 16 | JDBC | Driver updated (42.7.x) |

---

## Level 2: Container Diagram

### Diagram

```mermaid
C4Container
    title Container Diagram - ServiceForge (Target State)

    Person(dispatcher, "Dispatcher")
    Person(ai_agent, "AI Agent")
    
    Container_Boundary(serviceforge, "ServiceForge") {
        Container(spa, "React SPA", "React 18.3+, TypeScript 5.8+, Vite 6.x", "Single-page application")
        Container(api, "Spring Boot API", "Java 21, Spring Boot 4.0.x", "REST API with virtual threads")
        Container(mcp, "MCP Server", "Node.js 20+, TypeScript 5.8+", "Model Context Protocol server")
    }
    
    System_Ext(openai, "OpenAI API")
    ContainerDb(db, "PostgreSQL 16", "PostgreSQL", "Relational database")
    
    Rel(dispatcher, spa, "Uses", "HTTPS")
    Rel(spa, api, "Calls", "HTTPS/REST")
    Rel(ai_agent, mcp, "Automates", "stdio")
    Rel(mcp, api, "Calls", "HTTP/REST")
    Rel(api, openai, "Calls", "HTTPS/REST")
    Rel(api, db, "Reads/Writes", "JDBC")
```

### Containers

| Container | Technology | Port | Changes from E1 |
|-----------|------------|------|-----------------|
| **React SPA** | React 18.3+, TypeScript 5.8+, Vite 6.x | 5173 | **REWRITE** from Angular 17.3.0 |
| **Spring Boot API** | Java 21, Spring Boot 4.0.x | 8080 | **REWRITE** from Java 17 + Spring Boot 3.2.5 |
| **MCP Server** | Node.js 20+, TypeScript 5.8+ | stdio | Minor updates (Node 18 → 20) |
| **PostgreSQL 16** | PostgreSQL 16 | 5432 | Upgraded from PostgreSQL 15 |

### Container Responsibilities

#### React SPA (NEW)
**Purpose:** User interface for dispatchers

**Technology Stack:**
- React 18.3+ (functional components + hooks)
- TypeScript 5.8+ (strict mode)
- Vite 6.x (build tool, HMR < 100ms)
- Zustand 5.x (state management)
- React Router 7.x (routing)
- Material-UI 6.x (UI components)
- Axios 1.x (HTTP client)

**Key Features:**
- Technician calendar (Feature 1)
- Parts reservation UI (Feature 2 - NEW)
- Chat interface (Feature 3)

**Traceability to E1:**
- Replaces: `frontend/` (Angular 17.3.0)
- Component mapping in Section 9 of target-architecture.md

---

#### Spring Boot API (REWRITE)
**Purpose:** Business logic and data access

**Technology Stack:**
- Java 21 LTS (virtual threads, pattern matching)
- Spring Boot 4.0.x (new observability, virtual threads support)
- Hibernate 6.6.x (ORM)
- PostgreSQL JDBC 42.7.x (database driver)
- Flyway 10.x (schema migrations)

**Key Features:**
- REST API (11 endpoints)
- Pessimistic locking (parts reservation)
- Idempotency (request ID)
- Deterministic locking (deadlock prevention)

**Traceability to E1:**
- Replaces: `backend/` (Java 17 + Spring Boot 3.2.5)
- All controllers rewritten for Spring Boot 4
- Service layer logic preserved (behavioral equivalence)

---

#### MCP Server (MINOR UPDATES)
**Purpose:** AI agent integration

**Technology Stack:**
- Node.js 20+ (upgraded from 18)
- TypeScript 5.8+ (upgraded from 5.4)
- @modelcontextprotocol/sdk 1.12.1

**Key Features:**
- 2 MCP tools: `get_technician_availability`, `reserve_part_for_job`
- stdio communication with AI agents

**Traceability to E1:**
- Minimal changes from `mcp-server/`
- Node.js 18 → 20 upgrade
- TypeScript 5.4 → 5.8 upgrade

---

#### PostgreSQL 16 (UPGRADE)
**Purpose:** Data persistence

**Technology Stack:**
- PostgreSQL 16 (upgraded from 15)
- Schema unchanged (backward compatible)

**Key Features:**
- 5 tables: technicians, jobs, parts, reservations, chat_pending_reservations
- Foreign keys, CHECK constraints
- Row-level locking (SELECT FOR UPDATE)

**Traceability to E1:**
- Schema unchanged from E1
- In-place upgrade (PostgreSQL 15 → 16)

---

## Level 3: Component Diagram

### Backend Components (Spring Boot 4)

```mermaid
C4Component
    title Component Diagram - Spring Boot API (Target State)

    Container_Boundary(api, "Spring Boot API") {
        Component(controllers, "Controllers", "Spring MVC", "REST endpoints (11 endpoints)")
        Component(services, "Services", "Spring @Service", "Business logic")
        Component(repositories, "Repositories", "Spring Data JPA", "Data access")
        Component(entities, "Entities", "JPA", "Domain model (5 entities)")
        Component(critics, "Critics", "Business Rules", "Reservation approval logic")
        Component(clients, "Clients", "HTTP", "OpenAI API client")
    }
    
    ContainerDb(db, "PostgreSQL 16")
    System_Ext(openai, "OpenAI API")
    
    Rel(controllers, services, "Calls")
    Rel(services, repositories, "Calls")
    Rel(services, critics, "Calls")
    Rel(services, clients, "Calls")
    Rel(repositories, entities, "Maps")
    Rel(repositories, db, "Reads/Writes", "JDBC")
    Rel(clients, openai, "Calls", "HTTPS")
```

### Backend Component Details

| Component | Responsibility | Classes | Changes from E1 |
|-----------|----------------|---------|-----------------|
| **Controllers** | REST endpoints | 3 controllers, 11 endpoints | **REWRITE** for Spring Boot 4 |
| **Services** | Business logic | 3 services | Preserve logic, update APIs |
| **Repositories** | Data access | 5 repositories | Minor updates (Hibernate 6.6) |
| **Entities** | Domain model | 5 entities | No changes |
| **Critics** | Business rules | 2 critics | No changes |
| **Clients** | External APIs | 2 clients | No changes |

---

### Frontend Components (React)

```mermaid
C4Component
    title Component Diagram - React SPA (Target State)

    Container_Boundary(spa, "React SPA") {
        Component(pages, "Pages", "React Components", "Top-level routes (3 pages)")
        Component(features, "Features", "React Components", "Feature components (3 features)")
        Component(shared, "Shared", "React Components", "Reusable components (Header, Loading)")
        Component(hooks, "Hooks", "Custom Hooks", "API calls, state management")
        Component(stores, "Stores", "Zustand", "Global state (reservations, chat)")
        Component(api, "API Client", "Axios", "HTTP client")
    }
    
    Container(backend, "Spring Boot API")
    
    Rel(pages, features, "Renders")
    Rel(pages, shared, "Renders")
    Rel(features, hooks, "Calls")
    Rel(features, stores, "Reads/Writes")
    Rel(hooks, api, "Calls")
    Rel(api, backend, "Calls", "HTTPS/REST")
```

### Frontend Component Details

| Component | Responsibility | Files | Traceability to E1 |
|-----------|----------------|-------|-------------------|
| **Pages** | Top-level routes | 3 pages | NEW (Angular had no routing) |
| **Features** | Feature components | 3 features | Rewrite from Angular components |
| **Shared** | Reusable components | Header, Loading, ErrorBoundary | Rewrite from Angular components |
| **Hooks** | API calls, state | `useTechnicians()`, `useReservations()`, `useChat()` | NEW (replaces Angular services) |
| **Stores** | Global state | Zustand stores | NEW (replaces RxJS) |
| **API Client** | HTTP client | Axios | NEW (replaces Angular HttpClient) |

---

## Traceability Matrix

### Backend Traceability (E1 → E2)

| E1 Component (Spring Boot 3) | E2 Component (Spring Boot 4) | Migration Type |
|------------------------------|------------------------------|----------------|
| `TechnicianController` | `TechnicianController` | **REWRITE** (Spring Boot 4 patterns) |
| `ReservationController` | `ReservationController` | **REWRITE** (Spring Boot 4 patterns) |
| `ChatController` | `ChatController` | **REWRITE** (Spring Boot 4 patterns) |
| `TechnicianAvailabilityService` | `TechnicianAvailabilityService` | **UPDATE** (preserve logic) |
| `PartsReservationService` | `PartsReservationService` | **UPDATE** (preserve logic) |
| `ChatOrchestrator` | `ChatOrchestrator` | **UPDATE** (preserve logic) |
| `TechnicianRepository` | `TechnicianRepository` | **MINOR UPDATE** (Hibernate 6.6) |
| `JobRepository` | `JobRepository` | **MINOR UPDATE** (Hibernate 6.6) |
| `PartRepository` | `PartRepository` | **MINOR UPDATE** (Hibernate 6.6) |
| `ReservationRepository` | `ReservationRepository` | **MINOR UPDATE** (Hibernate 6.6) |
| `ChatPendingReservationRepository` | `ChatPendingReservationRepository` | **MINOR UPDATE** (Hibernate 6.6) |
| `Technician` | `Technician` | **NO CHANGE** |
| `Job` | `Job` | **NO CHANGE** |
| `Part` | `Part` | **NO CHANGE** |
| `Reservation` | `Reservation` | **NO CHANGE** |
| `ChatPendingReservation` | `ChatPendingReservation` | **NO CHANGE** |
| `ReservationCritic` | `ReservationCritic` | **NO CHANGE** |
| `RuleBasedReservationCritic` | `RuleBasedReservationCritic` | **NO CHANGE** |
| `OpenAiChatClient` | `OpenAiChatClient` | **NO CHANGE** |
| `McpStdioClient` | `McpStdioClient` | **NO CHANGE** |

**Summary:**
- **REWRITE:** 3 controllers (Spring Boot 4 breaking changes)
- **UPDATE:** 3 services (preserve logic, update APIs)
- **MINOR UPDATE:** 5 repositories (Hibernate 6.6)
- **NO CHANGE:** 10 classes (entities, critics, clients)

---

### Frontend Traceability (E1 → E2)

| E1 Component (Angular) | E2 Component (React) | Migration Type |
|------------------------|----------------------|----------------|
| `TechnicianCalendarComponent` | `TechnicianCalendar.tsx` | **REWRITE** (React functional component) |
| `ChatComponent` | `Chat.tsx` | **REWRITE** (React functional component) |
| `AppComponent` | `App.tsx` | **REWRITE** (React functional component) |
| `HeaderComponent` | `Header.tsx` | **REWRITE** (React functional component) |
| `TechnicianService` | `useTechnicians()` hook | **REWRITE** (custom hook) |
| `ChatService` | `useChat()` hook | **REWRITE** (custom hook) |
| N/A (MCP only) | `PartsReservation.tsx` | **NEW** (React component) |
| N/A (MCP only) | `useReservations()` hook | **NEW** (custom hook) |

**Summary:**
- **REWRITE:** 4 components (Angular → React)
- **NEW:** 2 components (Parts Reservation UI)
- **REWRITE:** 2 services → custom hooks

---

## Deployment Architecture

### Development Environment

```
┌─────────────────────────────────────────────────────────────┐
│ Developer Workstation                                        │
│                                                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐     │
│  │ React SPA    │  │ Spring Boot  │  │ PostgreSQL   │     │
│  │ (Vite dev)   │  │ (Maven)      │  │ (Docker)     │     │
│  │ Port 5173    │  │ Port 8080    │  │ Port 5432    │     │
│  └──────────────┘  └──────────────┘  └──────────────┘     │
│         │                  │                  │             │
│         └──────────────────┴──────────────────┘             │
│                     localhost                               │
└─────────────────────────────────────────────────────────────┘
```

**Commands:**
```bash
# Terminal 1: Backend
cd backend && mvn spring-boot:run

# Terminal 2: Frontend
cd frontend && npm run dev

# Terminal 3: Database
docker run -d -p 5432:5432 postgres:16-alpine
```

---

### Production Environment (Target)

```
┌─────────────────────────────────────────────────────────────┐
│ AWS / Cloud Provider                                         │
│                                                              │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ Load Balancer (ALB)                                   │  │
│  │ - HTTPS/TLS 1.3 termination                          │  │
│  │ - Rate limiting (100 req/min)                        │  │
│  └──────────────────────────────────────────────────────┘  │
│         │                                                    │
│         ├─────────────────┬─────────────────┐              │
│         │                 │                 │              │
│  ┌──────▼──────┐   ┌──────▼──────┐   ┌──────▼──────┐     │
│  │ Spring Boot │   │ Spring Boot │   │ Spring Boot │     │
│  │ Instance 1  │   │ Instance 2  │   │ Instance 3  │     │
│  │ (Docker)    │   │ (Docker)    │   │ (Docker)    │     │
│  └─────────────┘   └─────────────┘   └─────────────┘     │
│         │                 │                 │              │
│         └─────────────────┴─────────────────┘              │
│                           │                                 │
│                  ┌────────▼────────┐                       │
│                  │ PostgreSQL 16   │                       │
│                  │ (RDS)           │                       │
│                  └─────────────────┘                       │
│                                                              │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ Monitoring                                            │  │
│  │ - Prometheus (metrics)                               │  │
│  │ - Grafana (dashboards)                               │  │
│  │ - ELK (logs)                                         │  │
│  └──────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

**Key Features:**
- **Load Balancer:** HTTPS termination, rate limiting
- **Horizontal Scaling:** 3+ Spring Boot instances (stateless)
- **Database:** PostgreSQL 16 (AWS RDS, managed)
- **Monitoring:** Prometheus + Grafana + ELK
- **Secrets:** AWS Secrets Manager

---

## Technology Stack Summary

### Backend (Spring Boot 4)

| Layer | Technology | Version | Purpose |
|-------|------------|---------|---------|
| **Language** | Java | 21 LTS | Virtual threads, pattern matching |
| **Framework** | Spring Boot | 4.0.x | REST API, dependency injection |
| **ORM** | Hibernate | 6.6.x | Object-relational mapping |
| **Database** | PostgreSQL | 16 | Relational database |
| **Build** | Maven | 3.9.x | Build automation |
| **Testing** | JUnit 5 + Mockito | 5.x | Unit + integration tests |

---

### Frontend (React)

| Layer | Technology | Version | Purpose |
|-------|------------|---------|---------|
| **Framework** | React | 18.3+ | UI library |
| **Language** | TypeScript | 5.8+ | Type safety |
| **Build** | Vite | 6.x | Fast builds, HMR |
| **State** | Zustand | 5.x | State management |
| **Routing** | React Router | 7.x | Client-side routing |
| **Forms** | React Hook Form | 7.x | Form validation |
| **UI** | Material-UI | 6.x | UI components |
| **HTTP** | Axios | 1.x | HTTP client |
| **Testing** | Vitest + RTL | Latest | Unit + integration tests |

---

## Success Criteria

### Functional Equivalence
✅ All 11 API endpoints return identical responses (E1 vs E2)  
✅ All 3 features work identically (E2E tests pass)  
✅ Database state identical after same operations  

### Performance
✅ P95 response time ≤ E1 baseline (or better with virtual threads)  
✅ Frontend load time ≤ E1 baseline (Vite should be faster)  

### Quality
✅ Backend test coverage ≥ 85% (maintain E1 level)  
✅ Frontend test coverage ≥ 80% (improve from E1's 0%)  
✅ Zero high/critical CVEs  

---

**Document Owner:** Architecture Team  
**Approval Required:** Tech Lead, Product Owner  
**Traceability:** E1 architecture in `docs/reverse-engineering/17-architecture-c4.md`
