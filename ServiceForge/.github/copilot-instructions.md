# Copilot instructions — ServiceForge

Read `AGENTS.md` at the repo root first — it is the tool-agnostic entry point every tool in this repo shares. This file only adds Copilot-specific pointers.

## The pipeline

Any "develop this feature: `<intent>`" request must follow `pipeline/orchestration.md`: Requirements → Design → human approval of ADR/plan → Build → Test → human approval of results. Do not skip stages or begin building before approval.

## Role definitions

The Requirements (BA), Design, Build (Developer), Test, and Bugfix roles are defined under `.github/agents/*.md`. Read and follow the relevant role file. Reusable prompt files for Requirements, Design, Build, and Test are under `.github/prompts/`.

The support-ticket refund workflow is defined by `.github/agents/support-ticket-refund.agent.md`; it must read `pipeline/rules/refund-agent-guardrails.md` for every ticket and use `.github/agents/refund-critic.agent.md` before any payout.

The code review standard is `.github/instructions/review-checklist.instructions.md`. The review agent must apply it to every generated-code review; a review is incomplete while any applicable check is unresolved or marked Needs Human Decision.

After QA and before any PR, explicitly invoke `.github/agents/review-agent.agent.md` and persist its returned report to `docs/reviews/[story-id]-review.md`. Do not rely on automatic delegation or skip this gate.

## Skills

Load `.github/skills/build-code-skill/SKILL.md` before writing backend or frontend code — it has the package layout, DI style, REST conventions, and Angular conventions this repo expects. `.github/skills/spec-generation-skill/SKILL.md` and `.github/skills/migration-safety-skill/SKILL.md` apply to the BA role and to data-model changes respectively.

## Conventions to always respect

- PostgreSQL is the backend source of truth; evolve its schema with Flyway migrations and use Spring Data repositories. Never connect the frontend or MCP client directly to PostgreSQL.
- Constructor injection only on the backend; no HTTP calls inside Angular components, always through a service.
- Every feature has exactly one spec file under `pipeline/features/`, never merged with another feature's spec.
