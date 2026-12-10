# LLD: MCP Server

**Module:** MCP Server (Node.js stdio)  
**Complexity:** Medium (stdio protocol, backend integration, retry logic)

---

## Responsibilities
- Expose MCP tools for AI agents
- Call backend REST API
- Handle transient failures with retry logic
- Validate tool inputs

---

## APIs

### get_technician_availability(jobId, technicianId?, skill?)
**Returns:** { available: boolean, technicians: [...] }

**Logic:**
1. Validate jobId (numeric, > 0)
2. Call backend GET /api/technicians/availability
3. Filter by technicianId or skill (if provided)
4. Return availability result

---

### get_part_stock(jobId, sku)
**Returns:** { partId, onHandQuantity, availableQuantity }

**Logic:**
1. Validate jobId and sku
2. Call backend GET /api/jobs/{jobId}/parts/{sku}/availability
3. Return stock info

---

### reserve_part_for_job(jobId, sku, quantity, confirmed, requestId)
**Returns:** { reservationId, ... }

**Logic:**
1. Validate confirmed === true (guard)
2. Validate jobId, sku, quantity, requestId
3. Call backend POST /api/jobs/{jobId}/reservations
4. Retry 3 times on 5xx errors (exponential backoff)
5. Return reservation result

---

## Data
- **Reads:** None (calls backend)
- **Writes:** None (calls backend)

---

## Integrations
- Backend REST API (http://localhost:8080)

---

## Internal Design
- **Retry Logic:** 3 attempts, exponential backoff (1s, 2s, 4s)
- **No Retry:** 4xx errors (client errors)
- **Validation:** Input guards before backend calls
