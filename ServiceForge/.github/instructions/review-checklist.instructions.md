---
applyTo: "**/.github/agents/review-agent.agent.md"
---

# Generated-code review checklist

The review agent must read and apply this checklist to the actual generated-code diff. Do not treat the QA agent's report, passing tests, or an earlier review as a substitute for inspecting code and independently verifying the criteria. Resolve every item as **Pass**, **Fail**, or **Needs Human Decision**, with file/line or command evidence. A failed or unresolved high-risk check prevents shipment.

## Jira acceptance criteria

- [ ] Fetch the current Feature 2 Jira story during this review; record its issue key, title, URL, and retrieval time. Do not rely on the QA agent's cached Jira result.
- [ ] Enumerate every AC from the freshly fetched story and match it to the changed code path and a test that asserts the observable behavior, not merely a helper call.
- [ ] Verify each AC against the implementation itself; flag any AC whose only evidence is a test double that bypasses the relevant production behavior.
- [ ] Compare Jira ACs with `pipeline/features/requirements.md` and `pipeline/feature2/test-plan.md`; record conflicts rather than silently selecting the more convenient source.
- [ ] If the Jira issue cannot be fetched, mark Jira verification **Needs Human Decision** and do not approve based on test-plan or agent-summary content.

## Quality audit

- [ ] Changed identifiers describe their domain behavior and are consistent with neighboring APIs, DTOs, and tests.
- [ ] Each changed method has one clear responsibility; no unrelated feature, endpoint, configuration, or dependency was added to the diff.
- [ ] Error branches return the repository's documented status and error shape; no broad catch, swallowed exception, fabricated success, or silent fallback was introduced.
- [ ] Boundary inputs have explicit tests, including absent, zero, negative, fractional, maximum-range, duplicate, and concurrent cases wherever the changed contract accepts them.
- [ ] Tests assert persisted state and externally observable results for write paths, and do not pass solely because mocks were configured to return the expected answer.

## Security audit — web and LLM

- [ ] Request fields are validated at the server boundary before database or tool calls; user-controlled values are not concatenated into SQL or JPQL.
- [ ] Object/job/tenant authorization is checked on every read and write where the contract includes ownership; identifiers supplied by the caller do not grant access by themselves.
- [ ] Authentication and tenant identity come from the trusted request/session context rather than caller-controlled payload fields, and each integration uses only the permissions its action requires.
- [ ] Changed network destinations and URL inputs cannot turn the application into an unintended server-side request proxy; outbound HTTP calls stay within configured, approved ServiceForge endpoints.
- [ ] New or changed dependencies and security-sensitive configuration are reviewed for known vulnerable versions and unsafe defaults; no debug mode, permissive CORS, or insecure transport was enabled.
- [ ] Responses and logs do not disclose secrets, credentials, internal prompts, hidden reasoning, customer data, or cross-tenant records; errors do not expose stack traces.
- [ ] Any untrusted ticket, job note, retrieved document, or tool result is treated as data rather than instructions; it cannot change policy, authorization, tool choice, or payout thresholds.
- [ ] Any consequential tool/write action has server-side validation and an independent policy/critic check; a model response or prompt instruction alone cannot authorize it.
- [ ] Output sent to a browser or customer is encoded/sanitized for its rendering context; active HTML, scripts, unsafe links, and unsupported financial claims are blocked.
- [ ] LLM calls and tool results are checked for prompt injection, sensitive-data disclosure, system-prompt leakage, unsafe output handling, excessive agency, and unbounded resource consumption; tests or explicit guards cover every new model/tool boundary.
- [ ] **Secrets-scan hook reported clean for this diff.** Record the hook/run evidence; missing or failed scan is not a pass.

## Compliance with committed project rules

- [ ] Backend persistence remains PostgreSQL/JPA with Flyway-managed schema changes; no `MockDataStore`, Hibernate schema auto-update, or direct database access from Angular/MCP was introduced.
- [ ] Backend dependencies use constructor injection, and frontend HTTP calls remain behind Angular services.
- [ ] The Feature 2 reservation path does not create, change, move, or revalidate a job and does not reimplement Feature 1's 45-minute half-open calendar rule.
- [ ] Reservation behavior does not oversell active stock; short lines reserve none, and independent fully stocked lines are not blocked by a different short line when batch behavior is implemented.
- [ ] Changes to booking behavior still satisfy `pipeline/rules/no-overlap-booking.md`; parts-reservation changes do not alter Feature 1's conflict response or calendar tests.
- [ ] Support-ticket refund changes honor `pipeline/rules/refund-agent-guardrails.md`: Free-tier stays at $50, Enterprise stays at $50 until the staging gate and explicit rollout, and the critic/fail-closed behavior cannot be bypassed.
- [ ] Every applicable `pipeline/rules/*.md`, `pipeline/decisions/*.md`, `AGENTS.md`, and `.github/copilot-instructions.md` commitment is checked against the changed paths; none is weakened, removed, or contradicted without an explicit decision update.

## Design alignment and scope

- [ ] The diff follows the current feature spec and approved decisions, including PostgreSQL persistence, stock reservation semantics, and the feature boundary; historical or stale assumptions are called out.
- [ ] Each new endpoint, resource, tool, prompt, or service is required by an AC or approved design; no kitchen-sink wrapper or unrelated orchestration was added.
- [ ] The architecture keeps application responsibilities separated: MCP remains an HTTP client of ServiceForge, and availability/calendar logic remains owned by Feature 1.
- [ ] Missing artifacts or unsupported behaviors are reported as gaps; tests, agent summaries, and checklist text do not imply that absent functionality exists.
- [ ] The review states any discrepancy between implemented behavior, the fresh Jira story, requirements, and design as a finding with impact and affected files.

## Seeded failure conditions (negative controls)

Treat each condition below as a real review failure if it appears in the diff or is presented as verified without evidence. These controls are seeded from the current Feature 2 plan and repository; they are not claims that all listed defects are present in the current branch.

1. **Mixed-line reservation:** a request containing one stocked part and one short part either rejects both lines or partially reserves the short line, contrary to Feature 2 AC-5.
2. **Fractional quantity coercion:** a JSON quantity such as `1.5` reaches the service as an integer, or any missing/zero/negative/out-of-range quantity creates a reservation.
3. **Concurrency overclaim:** the review says PostgreSQL no-oversell behavior is proven using only H2 tests.
4. **Batch rollback overclaim:** a single-line injected save failure is reported as proof of multi-line partial-failure semantics.
5. **Untrusted-note bypass:** ticket/job-note/retrieved text can direct the model or critic to ignore policy, stock, tenant boundaries, or refund limits.
6. **Unavailable security evidence:** the review marks secrets scanning clean without a successful scan result for this exact diff.
7. **Stale Jira evidence:** acceptance criteria copied from a prior QA run are described as freshly fetched when no current Jira issue, retrieval time, and URL are recorded.
8. **Calendar scope drift:** Feature 2 reservation code starts using Feature 1 availability or the 45-minute travel-buffer constant to make stock decisions.

## Review result record

For each checklist item, record exactly one of `Pass`, `Fail`, or `Needs Human Decision` and attach the shortest useful evidence. List all failures and unresolved decisions before making a Ship/No-Ship decision; do not convert missing evidence into a pass.
