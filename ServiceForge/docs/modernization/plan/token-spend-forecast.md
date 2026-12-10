# Token Spend Forecast

**Project:** Stack Migration (Java 21 + Spring Boot 4 + React)  
**Model:** GPT-4 / Claude 3.5 Sonnet  
**Estimated Duration:** 20-24 weeks

---

## Token Usage Estimate

### Backend Migration (Java 21 + Spring Boot 4)
- **Controllers (6 files):** 15K tokens/file × 6 = 90K tokens
- **Services (8 files):** 12K tokens/file × 8 = 96K tokens
- **Repositories (5 files):** 5K tokens/file × 5 = 25K tokens
- **Configuration:** 20K tokens
- **Subtotal:** 231K tokens

### Frontend Rewrite (Angular → React)
- **Components (12 files):** 18K tokens/file × 12 = 216K tokens
- **Services (6 files):** 10K tokens/file × 6 = 60K tokens
- **State Management:** 30K tokens
- **Routing:** 15K tokens
- **Subtotal:** 321K tokens

### Testing & Integration
- **Unit Tests:** 80K tokens
- **Integration Tests:** 60K tokens
- **E2E Tests:** 40K tokens
- **Equivalence Tests:** 50K tokens
- **Subtotal:** 230K tokens

### Documentation & Review
- **Code Reviews:** 100K tokens
- **Documentation Updates:** 50K tokens
- **Subtotal:** 150K tokens

---

## Total Estimate

| Category | Tokens | Cost (GPT-4) | Cost (Claude) |
|----------|--------|--------------|---------------|
| Backend | 231K | $4.62 | $2.31 |
| Frontend | 321K | $6.42 | $3.21 |
| Testing | 230K | $4.60 | $2.30 |
| Documentation | 150K | $3.00 | $1.50 |
| **Total** | **932K** | **$18.64** | **$9.32** |

**Note:** Costs assume $0.02/1K tokens (GPT-4) or $0.01/1K tokens (Claude)

---

## Batch Grouping Strategy

**Sprint 1-2 (Backend):** 231K tokens  
**Sprint 3-4 (Infrastructure):** 50K tokens  
**Sprint 5-6 (React Core):** 160K tokens  
**Sprint 7-8 (React Features):** 161K tokens  
**Sprint 9-10 (Testing):** 230K tokens  
**Sprint 11-12 (Production):** 100K tokens

---

## Cache Strategy

- **Reuse E1 artifacts:** 50K tokens saved
- **Reuse architecture docs:** 30K tokens saved
- **Template reuse:** 20K tokens saved
- **Total Savings:** 100K tokens

**Net Estimate:** 832K tokens (~$16.64 GPT-4, ~$8.32 Claude)

---

**Recommendation:** Use Claude 3.5 Sonnet for cost efficiency (50% cheaper)
