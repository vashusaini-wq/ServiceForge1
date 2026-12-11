---
name: migration-safety-skill
description: Use whenever a change alters a persisted entity or database schema. Ensures the database migration and existing consumers remain compatible.
---

# Database Migration Safety Skill

## Why this exists

ServiceForge persists backend state in PostgreSQL. Entity changes must be coordinated with Flyway migrations, existing records, API consumers, seed initialization, and tests.

## The rule

Any change to a persisted entity (`Technician`, `Job`, `Part`, `Reservation`, or a new entity) must be:

1. **Versioned.** Add a Flyway migration under `backend/src/main/resources/db/migration/`; never rely on Hibernate auto-update.
2. **Data-safe.** Preserve existing rows and provide a safe backfill/default for new non-null columns before application code requires them.
3. **Checked against every consumer.** Check backend services/controllers and frontend API models/services before considering the change done.
4. **Reversible where practical.** Avoid destructive changes; document any irreversible data migration and recovery plan.

## When this is NOT enough

Database choice is recorded in `pipeline/decisions/postgresql-persistence.md`. Material changes to the database technology or persistence model still require an explicit decision under `pipeline/decisions/`.
