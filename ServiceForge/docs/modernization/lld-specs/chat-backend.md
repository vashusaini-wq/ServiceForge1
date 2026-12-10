# LLD: Chat Orchestrator Backend (Spring Boot 4)

**Module:** Chat Orchestrator  
**Stories:** M-006  
**Migration Type:** Backend Rewrite

---

## Responsibilities

- Orchestrate chat turn (user message → OpenAI → response)
- Store pending proposals (10-minute expiration)
- Confirm proposal (call PartsReservationService)
- Cancel proposal
- Handle OpenAI API failures gracefully

---

## APIs

### POST /api/chat/turn
**Body:** `ChatTurnRequest` (message, context)  
**Returns:** Chat response with optional proposal  
**Response:** `200 OK` with `ChatTurnResponse` | `400 Bad Request` | `500 Internal Server Error`

### POST /api/chat/proposals/confirm
**Body:** `ConfirmProposalRequest` (requestId)  
**Returns:** Reservation result  
**Response:** `200 OK` with `ChatTurnResponse` | `400 Bad Request` | `500 Internal Server Error`

### POST /api/chat/proposals/cancel
**Body:** `CancelProposalRequest` (requestId)  
**Returns:** Cancellation confirmation  
**Response:** `200 OK` with `ChatTurnResponse` | `400 Bad Request`

---

## Data

**Entities:** `ChatPendingReservation` (Hibernate 6.6)  
**DTOs:** `ChatTurnRequest`, `ChatTurnResponse`, `ProposalDTO` (Java 21 records)  
**Repositories:** `ChatPendingReservationRepository` (Spring Data JPA)

---

## Integrations

- OpenAI API (via `OpenAiChatClient`)
- MCP Server (via `McpStdioClient`)
- PartsReservationService (internal)
- PostgreSQL 16 (via Hibernate 6.6)

---

## Migration Notes

- **Java 21:** Use virtual threads for OpenAI API calls (non-blocking)
- **Spring Boot 4:** Update controller annotations
- **Error Handling:** Graceful degradation when OpenAI unavailable
- **Observability:** Add `@Observed` to all endpoints
- **Timeout:** Set OpenAI API timeout (30s)
