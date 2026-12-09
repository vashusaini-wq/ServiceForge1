# Feature 3 — Decision Log

## Scope amendment approved for Feature 2

On 2026-12-08, the user confirmed that the chat/MCP consumer changes listed in the Feature 2 requirements remain part of Feature 2 when needed to consume its reservation APIs. This supersedes any implication that those specific API-consumer changes must wait for Feature 3. Feature 3 continues to own the broader chat architecture and decisions below, including trusted-internal identity, one-use confirmation, and transcript handling.

Feature 2 chat requests are limited to 1,024 model output tokens, and a model response with more than three tool calls is rejected before any tool executes. Direct requests for internal prompts are refused before a model call. Free-form model text is not returned; no-tool responses use a fixed server-generated clarification.

The user confirmed on 2026-12-09 that the application is deployed only behind a trusted internal access boundary and is not publicly exposed.

## Decision: chat orchestration stays server-side

The Angular chat calls the Spring chat API. Spring calls the configured OpenAI-compatible chat-completions endpoint and mediates its allowlisted tool calls through an MCP client connected to the existing stdio ServiceForge server. Endpoint credentials remain server-side.

## Decision: chat is trusted-internal and uses the dispatcher identity

Feature 3 is limited to the trusted internal deployment and preserves the existing `dispatcher` identity for reservations. Public exposure or per-user authorization requires a separate decision.

## Decision: reservation proposals require one-use confirmation and expire after 10 minutes

The backend stores the exact job, SKU, quantity, expiry, and request ID for each pending reservation proposal. It invokes the reservation tool only after explicit confirmation, rejects expired or already-used proposals, and never accepts changed reservation parameters from the browser.

## Decision: retries reuse a stable reservation request ID

Each proposal has one request ID, forwarded by the MCP tool to the backend reservation API. A retry of that proposal uses the same ID so the backend idempotency behavior can return the original result rather than creating a distinct reservation request.

## Decision: do not persist chat transcripts

The browser retains bounded conversation context for the current session and sends it with each turn. The backend persists pending reservation proposals, not chat history.

## Decision: ambiguous requests fail closed

If a request lacks an exact job ID, SKU, quantity, or target, the chat asks for clarification and calls no tool.
