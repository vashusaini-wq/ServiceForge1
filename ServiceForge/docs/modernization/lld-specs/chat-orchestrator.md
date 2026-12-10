# LLD: ChatOrchestrator

**Module:** ChatOrchestrator  
**Complexity:** High (external API, MCP integration, state management)

---

## Responsibilities
- Process chat turns with OpenAI API
- Generate reservation proposals
- Manage proposal lifecycle (pending → confirmed/canceled/expired)
- Integrate with MCP tools for backend queries
- Handle circuit breaker fallback

---

## APIs

### processTurn(message, context)
**Returns:** ChatResponse (message, result, proposal)  
**Throws:** RuntimeException

**Logic:**
1. Build prompt with context (last 20 messages)
2. Call OpenAI API (with circuit breaker)
3. Parse response for reservation intent
4. If reservation intent:
   - Create pending proposal (expires in 10 minutes)
   - Return proposal
5. Else:
   - Return conversational response

---

### confirmProposal(requestId)
**Returns:** ChatResponse (message, result)  
**Throws:** IllegalArgumentException, IllegalStateException

**Logic:**
1. Find pending proposal by requestId
2. Validate not expired
3. Call PartsReservationService.reserve()
4. Update proposal status to CONFIRMED
5. Return result

---

## Data
- **Reads:** chat_pending_reservations
- **Writes:** chat_pending_reservations
- **External:** OpenAI API, MCP tools

---

## Integrations
- OpenAiChatClient (circuit breaker wrapper)
- McpStdioClient (tool execution)
- PartsReservationService (reservation creation)

---

## Internal Design
- **Circuit Breaker:** Resilience4j (5 failures → open, 60s half-open)
- **Fallback:** "Service temporarily unavailable" message
- **Expiry:** Background job cleans up expired proposals
- **Context Limit:** Last 20 messages only
