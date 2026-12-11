# Decision: persist ServiceForge backend data in PostgreSQL

**Status:** Approved by the user on 2026-11-28.

## Decision

Replace the backend's `MockDataStore` with PostgreSQL persistence through Spring Data JPA. The MCP server remains an HTTP client of the Spring API and does not connect to the database directly.

Use Flyway for versioned schema migrations, JPA repositories for persistence, and row-level locks for technician bookings and part reservations. Keep the 45-minute half-open travel-buffer rule, reservation idempotency, and existing REST response shapes.

## Rationale

The user explicitly requested PostgreSQL instead of the in-memory mock source. Persisted state is needed across backend restarts, while database locks and uniqueness constraints make the existing no-double-booking and no-overselling behavior apply across concurrent requests and backend instances.

## Operational behavior

- Local development uses PostgreSQL 16 via `docker compose up -d postgres`.
- Connection settings are configurable with `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD`. Compose defaults are local-development credentials only.
- Flyway creates the schema and inserts a small, labelled dispatch test dataset once; `SeedDataInitializer` adds the original starter technicians, part, and jobs only when their respective tables are empty. Existing records are not overwritten.
- PostgreSQL data survives backend restarts and is stored in the Compose volume. The test suite uses H2 in PostgreSQL compatibility mode; a PostgreSQL-backed deployment should also run the migrations before serving traffic.
- Existing in-memory records are not automatically copied into a pre-existing PostgreSQL database. The starter records are seeded when the new tables are empty.

## Supersedes

This decision supersedes the earlier no-database convention in `AGENTS.md`, `.github/copilot-instructions.md`, and `.github/skills/build-code-skill/SKILL.md`, and the Feature 2 draft assumption that stock and reservations reset on application restart. The feature requirements remain valid for reservation rules; only their historical storage assumption has changed.
