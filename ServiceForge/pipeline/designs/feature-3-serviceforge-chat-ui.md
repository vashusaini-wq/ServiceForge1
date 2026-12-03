# Feature 3 — ServiceForge Chat UI

## Architecture decision record

**Status:** Approved by the user on 2026-12-03  
**Requirements:** [feature-3-serviceforge-chat-ui.md](../features/feature-3-serviceforge-chat-ui.md)

### Context

The Angular app calls the Spring REST API. The TypeScript MCP server uses stdio and calls that API; a browser cannot connect to its stdio transport. The chat needs an existing private, OpenAI-compatible chat-completions endpoint with tool calling. The deployment is trusted/internal and the MCP integration uses the existing `dispatcher` identity.

### Decision

- Add an Angular chat experience backed by a Spring chat API. Angular never calls the model endpoint or MCP process directly.
- The Spring chat orchestrator calls the configured OpenAI-compatible endpoint and executes only supported returned tool calls through an MCP client connected to the existing stdio MCP server. MCP remains the API client; it does not connect to PostgreSQL.
- Configure endpoint URL, model, and credentials on the server. Do not send secrets to the browser or include them in logs or responses.
- Use a fixed allowlist for the existing tools: technician availability, part stock, and part reservation. Validate tool arguments server-side. Render assistant and tool content as escaped text.
- For reservations, create a server-side pending proposal containing the exact job ID, SKU, and quantity. Display those values in a confirmation card. Do not call the reservation tool until the user confirms that proposal. Cancel or expire it without calling the tool. A proposal expires after 10 minutes; confirmation is one-use.
- Persist pending proposals in PostgreSQL so expiry and one-use confirmation work across restarts and backend instances. Do not persist chat transcripts; the current browser conversation supplies bounded context for each turn.
- Give each proposal a stable request ID. Extend the MCP reservation tool to accept and forward that ID so a retry of the same confirmed proposal uses the same idempotency key. A tool result, not model prose, determines success.
- If required information is absent or ambiguous, ask for clarification and invoke no tool. On endpoint, MCP, or backend errors, report failure/uncertain status and never claim success.

### Alternatives and trade-offs

- **Browser-to-model or browser-to-MCP calls:** rejected because they expose credentials and cannot reach stdio safely.
- **Call Spring REST APIs directly from the chat instead of MCP:** rejected because the user requested the MCP capabilities.
- **Add an HTTP transport to the MCP server:** not selected; a Spring-side MCP client keeps the existing stdio server and app API boundary.
- **Let the model invoke reservation without a confirmation step:** rejected; model output is not human confirmation.
- **Retry with a fresh reservation ID:** rejected; it can create a second request after an uncertain result. The stable ID is a focused MCP-tool contract change to preserve backend idempotency.
- **Persist full chat history:** not selected for this feature; avoid retaining transcripts. The UI provides bounded current-session context.

### Risks and mitigations

- The backend must manage MCP process/client lifecycle, timeouts, missing runtime configuration, and process failure. Fail closed and leave existing non-chat API behavior unaffected.
- OpenAI-compatible endpoints vary in details. Keep endpoint configuration and wire-format handling in an adapter; integration tests must use the documented contract.
- Pending proposal state is persisted; use an atomic state transition to prevent concurrent confirmation and enforce the 10-minute expiry.
- The internal-only deployment and fixed `dispatcher` identity are not suitable for public access. Do not expose the chat API outside the trusted boundary without a separate authentication decision.
- Treat user messages, model output, and tool arguments as untrusted. Validate tool names and schemas server-side; never accept reservation parameters from a confirmation request instead of the stored proposal.

## Implementation plan

| ID | Task | Dependencies | Estimate | Done check |
|---|---|---|---:|---|
| T1 | Add server-side endpoint configuration and an OpenAI-compatible chat-completions adapter | None | 4–6 hours | Mocked contract tests verify request, tool-call parsing, response/error handling; secrets remain server-side. |
| T2 | Add a managed MCP client for the existing stdio server and pass stable reservation request IDs | None | 6–10 hours | Availability and stock calls work through MCP; reservation calls require confirmation and reuse the supplied request ID on retry. |
| T3 | Implement Spring chat orchestration, chat REST endpoints, and persisted pending proposals | T1, T2 | 8–12 hours | Tool allowlist and argument validation are enforced; proposal confirmation is atomic and one-use; cancellation/expiry invoke no reservation tool. |
| T4 | Build Angular chat, structured results, and reservation confirmation UI | T3 API contract (UI scaffolding may proceed in parallel) | 6–8 hours | Chat turns and structured outcomes render accessibly; confirmation card shows exact stored values; UI never reports success from assistant prose. |
| T5 | Integrate configuration and exercise end-to-end workflows | T1–T4 | 3–5 hours | Angular → Spring → agent endpoint/tool calls → MCP stdio → existing Spring API works in the trusted deployment; failure behavior is observable and safe. |
| T6 | Test acceptance criteria and failure cases | T5 | 8–12 hours | Tests cover all three tools, ambiguous input, confirmation/cancel/expiry, duplicate confirmation/retry, errors, and unchanged business rules. |

### Validation cases

- Missing or ambiguous job/SKU/quantity: clarify; assert zero MCP calls.
- Availability and stock reads: invoke only their matching allowlisted tools and display structured results.
- Reservation proposal, cancel, expiry, and confirmation: assert no write call before confirmation; exact parameters on confirmation; no call after cancel/expiry.
- Concurrent/repeated confirmation and lost response retry: assert one proposal/request ID and no duplicate reservation request.
- Tool shortage/error, endpoint timeout, and MCP process failure: never show success; surface an actionable safe status.
- Calendar, inventory, and reservation regressions: verify existing business rules remain authoritative.

### Approval

The user approved the proposed design and plan, selected the OpenAI-compatible tool-calling contract, internal trusted deployment with the existing dispatcher identity, stable reservation request IDs, 10-minute proposal expiry, and clarification without tool invocation for ambiguous requests.
