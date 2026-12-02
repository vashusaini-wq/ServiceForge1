# ServiceForge

A Field Service Management platform boilerplate: work orders, technician scheduling, parts inventory, a customer portal, SLA tracking, and mobile dispatch — deliberately bigger and messier than a toy app, with features built one after another over time.

**This boilerplate ships with Feature 1 — Technician Availability Calendar — already built**, as the worked reference for the agentic-engineering program built on top of it. Everything else (the parts-reservation feature, memory, tools, guardrails, testing, review, packaging) is built by the program on top of this starting point.

## Quick start

### Backend (Java 17 + Spring Boot 3)

Start the local PostgreSQL database from the repository root:

```powershell
docker compose up -d postgres
```

Then start the API:

```bash
cd backend
mvn spring-boot:run
```
Flyway creates the schema and adds a small, clearly named dispatch test dataset (technicians, jobs, parts, and one active reservation). These fixture rows are inserted once and are not overwritten on restart. PostgreSQL data persists across backend restarts. The local Compose credentials default to `serviceforge` / `serviceforge-local`; set `POSTGRES_PASSWORD` and `DATABASE_PASSWORD` to the same value to override them. Configure other connections with `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD`.

The API runs on `http://localhost:8080`. Key endpoints:
- `GET /api/technicians` — list technicians
- `GET /api/technicians/{id}/jobs` — a technician's scheduled jobs
- `GET /api/technicians/availability?startTime=...&endTime=...` — check a proposed time window using existing travel-buffer rules
- `GET /api/jobs` and `GET /api/jobs/{id}` — list jobs or look one up by numeric ID
- `POST /api/jobs` — book a new job (`{ "technicianId": 1, "customerName": "...", "startTime": "2026-07-10T09:00:00", "endTime": "2026-07-10T11:00:00" }`)
- `GET /api/parts` and `GET /api/parts/{partId}/availability` — read stock
- `POST /api/jobs/{jobId}/reservations` — reserve available stock with a request ID

### Frontend (Angular)
```bash
cd frontend
npm install
npm start
```
Runs on `http://localhost:4200` and calls the backend above.

### Local MCP server

The local MCP client exposes focused job, technician-availability, stock-check, and explicit-confirmation reservation tools:

```powershell
cd mcp-server
npm install
npm start
```

See [`mcp-server/README.md`](mcp-server/README.md) for IDE host configuration and tests. The MCP server expects the backend at `http://localhost:8080/api`.

### Backend tests

```powershell
cd backend
mvn test
```

Tests use an isolated H2 database in PostgreSQL compatibility mode; local development and runtime use PostgreSQL.

## For anyone directing an AI coding agent in this repo

Start at **[`AGENTS.md`](AGENTS.md)**. It's the entry point for Claude Code, GitHub Copilot, Codex, or any equivalent tool, and it points to everything else: the orchestration pipeline, the agent role definitions, the skills, and the feature specs.

## What's deliberately here

- A real, working technician-booking flow (list technicians → view their jobs → book a new one).
- A real bug in that flow (see `pipeline/features/feature-1-technician-availability.md` and `pipeline/decisions/feature-1-decisions.md` — no spoilers here).
- Pre-baked agent, skill, and pipeline artifacts, ready to extend — Feature 2's requirements draft is under human review in `pipeline/features/requirements.md`.
