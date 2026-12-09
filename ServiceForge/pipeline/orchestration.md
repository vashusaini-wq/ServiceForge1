# The "develop this feature" workflow

This is the tool-agnostic workflow for developing a feature in ServiceForge. It separates understanding, design, implementation, and validation so each agent has one clear responsibility. Tool-specific instructions in `AGENTS.md`, `CLAUDE.md`, and `.github/copilot-instructions.md` point here.

## Trigger

Start with:

> **"Develop this feature: `<intent>`"**

The workflow coordinates four specialized agents. The human sets priorities, resolves business decisions, and approves the design and test results. Agents must not silently fill gaps with invented policy.

## Workflow at a glance

```text
0. Memory Read
        ↓
Requirements Agent
        ↓
Design Agent
        ↓
Human approves ADR and plan
        ↓
Build Agent
        ↓
Test Agent
        ↓
Review Agent (explicit invocation)
        ↓
Human approves test and review results
        ↓
Memory Write
        ↓
PR stage
```

Each stage receives the prior accepted output and returns a defined artifact. The next stage does not start until its required input and approval are available.

## 0. Memory Read — retrieve relevant project history

- **When:** Before Requirements begins.
- **Read:** Review relevant feature specifications and decision logs under `pipeline/features/` and `pipeline/decisions/`, applicable rules under `pipeline/rules/`, and `pipeline/build-journal.md`.
- **Use:** Carry forward applicable decisions, constraints, and lessons to Requirements and Design. Identify conflicts or superseded decisions explicitly; do not treat historical assumptions as current requirements.
- **Handoff:** Include the relevant findings in the context passed to Requirements. Continue to check existing feature specifications and decision logs for dependencies during Requirements.

## 1. Requirements Agent — understand the feature

- **Role:** `.github/agents/ba-agent.agent.md`
- **Skill:** `.github/skills/spec-generation-skill/SKILL.md`
- **Input:** Feature request, business requirements, existing feature specs, and relevant decision logs.
- **Work:** Identify user needs, scope, user stories, acceptance criteria, constraints, assumptions, and open questions. Check every existing file under `pipeline/features/` and `pipeline/decisions/` for dependencies.
- **Output:** One draft feature specification under `pipeline/features/` (or `requirements.md` when explicitly requested). It must include testable acceptance criteria and label unresolved decisions.
- **Handoff:** Workflow sends the draft to Design. The Requirements Agent does not design the architecture or write application code.

## 2. Design Agent — choose the technical approach

- **Role:** `.github/agents/design-agent.agent.md`
- **Input:** Requirements draft, business constraints, relevant prior decisions, and the implementation-plan request.
- **Work:** Challenge requirements for ambiguity, then define the solution architecture, component interactions, data flow, alternatives, trade-offs, and risks. Write an ADR and a build-ready task plan as requested. Do not write application code.
- **Output:** Proposed ADR and implementation plan, with assumptions and open questions visible.
- **Handoff:** Human reviews priorities and trade-offs and explicitly approves the ADR and plan. Build must not begin before this approval. If there are unresolved decisions affecting behavior, Design asks the human rather than choosing a policy.

## 3. Build Agent — implement the approved design

- **Role:** `.github/agents/developer-agent.agent.md`
- **Skills:** `.github/skills/build-code-skill/SKILL.md`; also `.github/skills/migration-safety-skill/SKILL.md` for data-model changes.
- **Input:** Human-approved ADR and plan, accepted feature specification, relevant decision logs, and active rules under `pipeline/rules/*.md`.
- **Work:** Implement only the approved scope, following task dependencies and repository conventions. For parts reservation, the protected Reserve Part action must recheck stock and prevent duplicate reservation as specified.
- **Output:** Working code and an implementation summary identifying changed files and unresolved questions.
- **Handoff:** Workflow starts Test only when the implementation is available. The Build Agent does not change requirements or claim test results.

## 4. Test Agent — verify the business rules

- **Role:** `.github/agents/tester-agent.agent.md`
- **Feature 2 QA execution:** Use `.github/agents/qa-agent.agent.md` to produce the real suite run and AC mapping; the next required stage is an explicit Review Agent invocation.
- **Input:** Accepted feature specification and acceptance criteria, approved design, and built changes.
- **Work:** Write and run tests against the stated criteria. At minimum for parts reservation, verify no-stock behavior, two users competing for the last unit, and same-request retries. Report test failures and unrun/blocked checks explicitly.
- **Output:** Test code and a pass/fail report by acceptance criterion, with evidence and defect reproduction details.
- **Handoff:** After QA completes and test results are available, explicitly invoke the Review Agent. Failed tests return to Build for fixes, then Test reruns affected checks; requirements do not change merely to make a test pass.

## 5. Review Agent — independently gate the change before PR

- **Role:** `.github/agents/review-agent.agent.md`
- **Checklist:** `.github/instructions/review-checklist.instructions.md`
- **Input:** QA results and captured test output, the actual code diff, current feature requirements/design, project rules/decisions, and a fresh Jira story retrieval by the Review Agent.
- **Invocation:** This is a required, explicit stage after QA and before any PR is opened or updated. In VS Code, select **review-agent** from the custom-agent picker and ask it to review the current feature diff; do not rely on automatic delegation or treat the QA report as a substitute. Its first action must be reading the checklist by path. The Review Agent has read/search and its scoped Jira MCP tool only.
- **Work:** Apply every checklist item in order, independently verify each Jira AC against code and observable test evidence, and report each item as Pass, Fail, or Needs Human Decision. Missing Jira access, secrets-scan evidence, or other required verification stays unresolved; never convert it to a pass.
- **Output:** Complete Markdown review report with prioritized findings and a final Ship/No-Ship decision. Because the agent is read-only, the caller persists its returned report to `docs/reviews/[story-id]-review.md`.
- **Handoff:** Only after the review report is persisted and all Fail / Needs Human Decision items are addressed may the human approve moving to the PR stage. No-Ship or unresolved items route back to the responsible stage for changes and a fresh QA/review run.

## Memory Write — after review approval

- **When:** After the human approves the test and review results, before the PR stage.
- **Write:** Record confirmed, reusable feature decisions in `pipeline/decisions/feature-N-decisions.md`, creating or updating the file for the feature. Add a concise entry to `pipeline/build-journal.md` only for a durable implementation or process lesson that future work needs.
- **Keep it reliable:** Store decisions and lessons supported by the approved design, implementation, and review. Do not record unresolved findings, rejected approaches as current decisions, credentials, or a duplicate of the review report. If review changes are required, wait until the updated work has passed review and is approved before writing its memory.
- **Handoff:** Make the updated decision log available to future Memory Read steps; then continue to the PR stage.

## Human checkpoints and safe recovery

1. Human sets priorities and resolves business trade-offs.
2. Human approves the ADR and task plan before Build.
3. Human reviews QA results and explicitly invokes the Review Agent.
4. Human reviews the complete review report and approves; Memory Write follows before the PR stage.

These are project workflow approvals. They are separate from any runtime business-rule check (such as a reservation critic), which must pass before an individual reservation is finalized.

At any stage, stop and ask the human if inputs conflict, a required behavior is undecided, or the next stage cannot proceed. Do not turn a blocked or unrun test into a pass. Workflow records the open question or failure and routes it to the responsible prior stage.

## Running the workflow

- **Claude Code:** Read this file and the matching role definitions in `.github/agents/`; run Requirements → Design → human approval → Build → Test → explicitly invoke Review → human approval → PR.
- **GitHub Copilot:** Use the matching prompt files in `.github/prompts/` for each role; explicitly select and invoke `review-agent` after QA and before PR, pausing for human approval at the stated gates.
- **Codex / other tools:** Read this file and the role definitions in `.github/agents/`; pass each stage's output to the next, explicitly invoke Review after QA, and pause at the human gates.
- **Without an agent tool:** A person can perform the same stages using the role definitions as checklists.
