# Token Spend Forecast

**Generated:** 2026-12-10  
**Purpose:** Estimate AI token usage for automated transformations

---

## Token Estimation Model

**Assumptions:**
- GPT-4 Turbo pricing: $10/1M input tokens, $30/1M output tokens
- Average file size: 200 lines = 1,000 tokens
- Transformation ratio: 3:1 input:output (read 3x, write 1x)
- Batch processing: 5 files per batch (shared context)

---

## Module Token Estimates

| Module | Files | Lines | Input Tokens | Output Tokens | Cost |
|--------|-------|-------|--------------|---------------|------|
| **ReservationController** | 1 | 150 | 2,250 | 750 | $0.05 |
| **ChatController** | 1 | 100 | 1,500 | 500 | $0.03 |
| **TechnicianAvailabilityService** | 1 | 200 | 3,000 | 1,000 | $0.06 |
| **PartsReservationService** | 1 | 300 | 4,500 | 1,500 | $0.09 |
| **Angular Services (2)** | 2 | 150 | 2,250 | 750 | $0.05 |
| **MCP Server** | 3 | 400 | 6,000 | 2,000 | $0.12 |
| **Security Headers** | 1 | 50 | 750 | 250 | $0.02 |
| **Structured Logging** | 1 | 100 | 1,500 | 500 | $0.03 |
| **Circuit Breaker** | 1 | 150 | 2,250 | 750 | $0.05 |
| **Error Handling** | 1 | 100 | 1,500 | 500 | $0.03 |
| **Total** | 13 | 1,700 | 25,500 | 8,500 | $0.53 |

**Note:** Costs are negligible (<$1 total) — manual review time dominates

---

## Batch Grouping Strategy

### Batch 1: Backend Controllers (Sprint 3)
**Files:** ReservationController, ChatController  
**Input Tokens:** 3,750  
**Output Tokens:** 1,250  
**Cost:** $0.08  
**Shared Context:** REST API patterns, error handling, DTO mapping

---

### Batch 2: Backend Services (Sprint 3)
**Files:** TechnicianAvailabilityService, PartsReservationService  
**Input Tokens:** 7,500  
**Output Tokens:** 2,500  
**Cost:** $0.15  
**Shared Context:** Business logic, transaction management, repository usage

---

### Batch 3: Frontend Services (Sprint 5)
**Files:** TechnicianService, ChatService  
**Input Tokens:** 2,250  
**Output Tokens:** 750  
**Cost:** $0.05  
**Shared Context:** HttpClient, error handling, RxJS observables

---

### Batch 4: MCP Server (Sprint 4)
**Files:** index.ts, tools/*.ts  
**Input Tokens:** 6,000  
**Output Tokens:** 2,000  
**Cost:** $0.12  
**Shared Context:** MCP protocol, Zod validation, fetch API

---

### Batch 5: Cross-Cutting Concerns (Sprint 2-3)
**Files:** Security headers, logging, circuit breaker, error handling  
**Input Tokens:** 6,000  
**Output Tokens:** 2,000  
**Cost:** $0.12  
**Shared Context:** Spring Boot configuration, AOP, filters

---

## Cache Strategy

### Prompt Caching (GPT-4 Turbo)
**Cacheable Context:**
- Spring Boot best practices (5,000 tokens)
- Angular best practices (5,000 tokens)
- MCP protocol spec (3,000 tokens)
- Project coding standards (2,000 tokens)

**Total Cacheable:** 15,000 tokens  
**Cache Hit Rate:** 80% (after first batch)  
**Savings:** 12,000 tokens × $0.01/1K = $0.12 per batch

**Effective Cost with Caching:**
- Batch 1: $0.08 (no cache)
- Batch 2-5: $0.05 each (80% cache hit)
- **Total:** $0.28 (47% savings)

---

## Token Spend by Sprint

| Sprint | Batches | Input Tokens | Output Tokens | Cost | Cumulative |
|--------|---------|--------------|---------------|------|------------|
| **Sprint 1** | 0 | 0 | 0 | $0.00 | $0.00 |
| **Sprint 2** | 1 (Batch 5) | 6,000 | 2,000 | $0.12 | $0.12 |
| **Sprint 3** | 2 (Batch 1-2) | 11,250 | 3,750 | $0.18 | $0.30 |
| **Sprint 4** | 1 (Batch 4) | 6,000 | 2,000 | $0.05 | $0.35 |
| **Sprint 5** | 1 (Batch 3) | 2,250 | 750 | $0.03 | $0.38 |
| **Sprint 6** | 0 | 0 | 0 | $0.00 | $0.38 |
| **Total** | 5 | 25,500 | 8,500 | $0.38 | - |

**Note:** Sprint 6 is manual rewrite (no AI transformation)

---

## Cost Comparison

| Approach | Time (days) | Cost | Notes |
|----------|-------------|------|-------|
| **Manual Coding** | 15 | $15,000 | 2 devs × 7.5 days × $1,000/day |
| **AI-Assisted** | 8 | $8,000 + $0.38 | 2 devs × 4 days × $1,000/day + tokens |
| **Savings** | 7 days | $7,000 | 47% time savings |

**ROI:** $7,000 savings / $0.38 token cost = 18,421x return

---

## Token Budget by Task

| Task | Input Tokens | Output Tokens | Cost |
|------|--------------|---------------|------|
| **T2.2: Structured Logging** | 1,500 | 500 | $0.03 |
| **T2.3: Actuator Metrics** | 750 | 250 | $0.02 |
| **T3.1: Circuit Breaker** | 2,250 | 750 | $0.05 |
| **T3.2: MCP Retry Logic** | 1,500 | 500 | $0.03 |
| **T3.3: Error Responses** | 1,500 | 500 | $0.03 |
| **T3.5: Integration Tests** | 4,500 | 1,500 | $0.09 |
| **T4.1: MCP Integration Tests** | 6,000 | 2,000 | $0.12 |
| **T5.1: Frontend Unit Tests** | 4,500 | 1,500 | $0.09 |
| **T6.1: Chat Unit Tests** | 3,000 | 1,000 | $0.06 |
| **Total** | 25,500 | 8,500 | $0.53 |

**With Caching:** $0.38 (28% savings)

---

## Recommendations

### 1. Use Prompt Caching
- Cache project standards, framework docs
- 47% cost savings after first batch
- Faster response times

### 2. Batch Related Files
- Group by layer (controllers, services, etc.)
- Share context across files
- Reduce redundant prompts

### 3. Manual Review Required
- AI generates code, human reviews
- Focus AI on boilerplate (logging, metrics)
- Manual work on complex logic (ChatOrchestrator)

### 4. Incremental Transformation
- Transform one batch per sprint
- Validate before next batch
- Rollback if quality issues

---

## Risk: Token Cost Overruns

**Scenario:** Transformations require more iterations than estimated

**Mitigation:**
- Set token budget per task ($0.10 max)
- Monitor token usage in real-time
- Fall back to manual coding if budget exceeded

**Worst Case:** 10x overrun = $3.80 total (still negligible)

---

**Summary:** Token costs are negligible (<$1 total). Focus on quality, not cost.
