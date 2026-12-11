---
name: build-code-skill
description: Use whenever writing or modifying backend (Java/Spring Boot) or frontend (Angular) code in this repo. Covers package layout, dependency-injection style, REST response shapes, and component/service conventions. Load this before implementing any feature spec.
---

# Build Code Skill — ServiceForge stack conventions

## Backend (Java 17 + Spring Boot 3)

**Package layout — package by layer, not by feature:**
```
com.serviceforge.model        - JPA entities (Technician, Job, JobStatus, ...)
com.serviceforge.data         - Spring Data JPA repositories and database initialization
com.serviceforge.service      - business logic
com.serviceforge.controller   - REST endpoints
com.serviceforge.dto          - request/response shapes that aren't raw models
```

**Dependency injection:** constructor injection only. No `@Autowired` on fields.

**REST conventions:**
- Every endpoint returns `ResponseEntity<T>`.
- Not-found → `404` with an `ApiError` body (`{ "message": "..." }`).
- Bad input → `400` with an `ApiError` body.
- Successful creation → `201` with the created resource.

**Persistence:** PostgreSQL is the backend source of truth. Use Spring Data repositories and add schema changes as Flyway migrations under `src/main/resources/db/migration/`. Do not use Hibernate schema auto-update or add an in-memory production fallback. Starter records are initialized only when their tables are empty; existing database records must be preserved.

## Frontend (Angular)

**Structure:** one component per screen area under `src/app/`; a `services/` folder for anything that talks to the backend; a `models/` folder for TypeScript interfaces mirroring the backend DTOs.

**Rule:** components render and delegate. No `HttpClient` calls inside a component — always go through a service.

**HTTP base URL:** read from `environment.apiBaseUrl`, never hardcoded in a component or service body.

## Both sides

Do not introduce a new external dependency (a database driver, an auth library, a new frontend UI kit) without checking whether it should first be a recorded decision — see `.github/skills/migration-safety-skill/SKILL.md` for the data-model case specifically.
