# Feature 3 — ServiceForge Natural-Language Chat UI

| Field | Value |
|---|---|
| **Status** | Built; tests human-approved; live endpoint verification pending configuration |
| **One-line intent** | Let a user of the existing Angular app use natural-language chat to check technician availability, check part stock, and reserve a part for a job through the ServiceForge MCP server. |
| **Depends on** | **Feature 1 decision — “Decision: booking conflicts use half-open reserved intervals”** in `pipeline/decisions/feature-1-decisions.md`; technician-availability results shown by chat must reflect the existing calendar behavior, not redefine it. **PostgreSQL persistence decision — “Decision”** in `pipeline/decisions/postgresql-persistence.md`; it records that the MCP server remains an HTTP client of the Spring API and does not connect directly to PostgreSQL. **Feature 2 — “Check Stock and Reserve Parts for a Scheduled Job”** in `pipeline/features/requirements.md`; this UI must preserve its reservation and stock acceptance criteria. |
| **In scope** | Add a natural-language chat surface to the existing Angular app for checking technician availability, checking part stock, and reserving a part for a job. Use the existing private agent endpoint with an OpenAI-compatible chat-completions/tool-calling contract. A Spring backend chat orchestrator calls the endpoint and mediates tool calls through a server-side MCP client connected to the existing stdio server. Keep endpoint credentials server-side. The app is for a trusted internal deployment and uses the existing `dispatcher` identity. Reservation requires an explicit confirmation, a 10-minute proposal expiry, and a stable request ID per proposal for safe retries. Ambiguous or incomplete requests must be clarified without calling a tool. |
| **Out of scope** | Replacing the Angular app; changing technician scheduling, inventory, or reservation business rules; adding other model providers or exposing credentials to the browser; adding inventory administration, purchasing, replenishment, low-stock alerts, reservation release, or appointment booking; adding public access or per-user authentication. |
| **Definition of Done** | - A user can enter a natural-language message and see it and the resulting structured outcome in the conversation.<br>- End-to-end tests show the three supported actions invoke their corresponding MCP tools through the server-side bridge.<br>- Ambiguous or incomplete requests ask for clarification and invoke no tool.<br>- A reservation proposal displays the exact job, SKU, and quantity and expires after 10 minutes; canceling or confirming an expired proposal invokes no reservation tool.<br>- Confirmation is one-use and uses a stable request ID; retries do not create a second distinct reservation.<br>- The UI reports reservation success only when the MCP/backend result confirms it.<br>- Tests confirm existing technician-calendar, stock, and reservation business rules remain unchanged, and endpoint credentials are never exposed to Angular. |

## Artifacts this feature touches
- `README.md`
- `pipeline/decisions/feature-3-decisions.md`
- `pipeline/designs/feature-3-serviceforge-chat-ui.md`
- `backend/src/main/resources/application.properties`
- `backend/src/main/resources/db/migration/V3__add_chat_pending_reservations.sql`
- `backend/src/main/java/com/serviceforge/model/PendingReservationStatus.java`
- `backend/src/main/java/com/serviceforge/model/ChatPendingReservation.java`
- `backend/src/main/java/com/serviceforge/data/ChatPendingReservationRepository.java`
- `backend/src/main/java/com/serviceforge/dto/ChatTurnRequest.java`
- `backend/src/main/java/com/serviceforge/dto/ChatContextMessage.java`
- `backend/src/main/java/com/serviceforge/dto/ChatTurnResponse.java`
- `backend/src/main/java/com/serviceforge/dto/ProposalActionRequest.java`
- `backend/src/main/java/com/serviceforge/service/OpenAiChatClient.java`
- `backend/src/main/java/com/serviceforge/service/McpStdioClient.java`
- `backend/src/main/java/com/serviceforge/service/ChatOrchestrator.java`
- `backend/src/main/java/com/serviceforge/controller/ChatController.java`
- `backend/src/test/java/com/serviceforge/service/ChatOrchestratorTest.java`
- `mcp-server/src/index.ts`
- `mcp-server/test/server.test.js`
- `frontend/src/app/models/chat.model.ts`
- `frontend/src/app/services/chat.service.ts`
- `frontend/src/app/chat/chat.component.ts`
- `frontend/src/app/chat/chat.component.html`
- `frontend/src/app/chat/chat.component.css`
- `frontend/src/app/app.module.ts`
- `frontend/src/app/app.component.html`

## Human clarifications

- The UI belongs in the existing Angular app and should be a natural-language chat, not a structured dispatch console.
- The chat should use the existing private agent endpoint, which supports MCP tools, and a server-side bridge to the current stdio MCP server.
- The endpoint uses an OpenAI-compatible chat-completions/tool-calling contract; the backend executes returned tool calls.
- Keep any endpoint credentials server-side. The app is for a trusted internal deployment and keeps the existing `dispatcher` identity.
- Reservation proposals expire after 10 minutes and use a stable request ID for safe retries.
- Ask for clarification and make no tool call when required request details are ambiguous or missing.
