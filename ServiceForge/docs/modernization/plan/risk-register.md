# Risk Register

**Generated:** 2026-12-10  
**Total Risks:** 15

---

## Risk Categories

| Category | Count | Severity Distribution |
|----------|-------|----------------------|
| **Technical** | 7 | High: 3, Medium: 3, Low: 1 |
| **Security** | 3 | High: 2, Medium: 1 |
| **Operational** | 3 | Medium: 2, Low: 1 |
| **Quality** | 2 | High: 1, Medium: 1 |

---

## High Severity Risks

### R1: Frontend Zero Test Coverage
**Severity:** High  
**Category:** Quality  
**Owner:** Frontend Lead  
**Impact:** Regressions during rewrite, delayed delivery  
**Probability:** High (no existing tests)  
**Action:**
- Write tests incrementally (Sprint 5-6)
- Use feature flags for gradual rollout
- Manual QA before each release

**Mitigation Status:** In Progress (Sprint 5)

---

### R2: ChatOrchestrator Complexity
**Severity:** High  
**Category:** Technical  
**Owner:** Backend Lead  
**Impact:** Redesign takes longer than estimated, production issues  
**Probability:** Medium (complex orchestration)  
**Action:**
- Prototype in sandbox environment
- Add circuit breaker + retry logic
- Load test before production

**Mitigation Status:** Planned (Sprint 6)

---

### R3: HTTPS Configuration Errors
**Severity:** High  
**Category:** Security  
**Owner:** DevOps Lead  
**Impact:** Downtime, security vulnerabilities  
**Probability:** Low (well-documented process)  
**Action:**
- Test in staging environment first
- Use Let's Encrypt staging API
- Rollback plan documented

**Mitigation Status:** Planned (Sprint 1)

---

### R4: Secrets Migration Failure
**Severity:** High  
**Category:** Security  
**Owner:** DevOps Lead  
**Impact:** Backend cannot start, data breach  
**Probability:** Low (AWS Secrets Manager is mature)  
**Action:**
- Test in dev environment first
- Keep fallback to environment variables
- Document rollback procedure

**Mitigation Status:** Planned (Sprint 1)

---

### R5: Load Test Failures
**Severity:** High  
**Category:** Quality  
**Owner:** QA Lead  
**Impact:** Performance issues in production  
**Probability:** Medium (no baseline data)  
**Action:**
- Run load tests in Sprint 6
- Identify bottlenecks early
- Optimize before production

**Mitigation Status:** Planned (Sprint 6)

---

## Medium Severity Risks

### R6: Angular Upgrade Breaking Changes
**Severity:** Medium  
**Category:** Technical  
**Owner:** Frontend Lead  
**Impact:** Components break, delayed delivery  
**Probability:** Low (minor version upgrade)  
**Action:**
- Review Angular 17.3.12 changelog
- Test all components after upgrade
- Rollback if critical issues found

**Mitigation Status:** Planned (Sprint 1)

---

### R7: Circuit Breaker Misconfiguration
**Severity:** Medium  
**Category:** Technical  
**Owner:** Backend Lead  
**Impact:** False positives, degraded UX  
**Probability:** Medium (new technology)  
**Action:**
- Start with conservative thresholds
- Monitor circuit breaker metrics
- Tune based on production data

**Mitigation Status:** Planned (Sprint 3)

---

### R8: Database Backup Failures
**Severity:** Medium  
**Category:** Operational  
**Owner:** DevOps Lead  
**Impact:** Data loss, long recovery time  
**Probability:** Low (pg_dump is mature)  
**Action:**
- Test restore procedure monthly
- Monitor backup job success
- Alert on backup failures

**Mitigation Status:** Planned (Sprint 4)

---

### R9: Prometheus/Grafana Overhead
**Severity:** Medium  
**Category:** Operational  
**Owner:** DevOps Lead  
**Impact:** Increased resource usage, cost  
**Probability:** Low (lightweight stack)  
**Action:**
- Monitor resource usage
- Tune scrape intervals
- Use sampling for high-cardinality metrics

**Mitigation Status:** Planned (Sprint 2)

---

### R10: MCP Integration Test Gaps
**Severity:** Medium  
**Category:** Technical  
**Owner:** Backend Lead  
**Impact:** MCP server breaks, AI agent fails  
**Probability:** Medium (no existing tests)  
**Action:**
- Write integration tests in Sprint 4
- Test all MCP tools end-to-end
- Add to CI/CD pipeline

**Mitigation Status:** Planned (Sprint 4)

---

### R11: Dead Code Removal Side Effects
**Severity:** Medium  
**Category:** Technical  
**Owner:** Backend Lead  
**Impact:** Unexpected breakage, rollback needed  
**Probability:** Low (verified no callers)  
**Action:**
- Final verification before removal
- Monitor logs after deployment
- Rollback plan ready

**Mitigation Status:** Planned (Sprint 1)

---

### R12: Security Audit Findings
**Severity:** Medium  
**Category:** Security  
**Owner:** Security Lead  
**Impact:** Delayed production, remediation work  
**Probability:** Medium (first audit)  
**Action:**
- Schedule audit early (Sprint 6)
- Budget time for remediation
- Prioritize critical findings

**Mitigation Status:** Planned (Sprint 6)

---

## Low Severity Risks

### R13: Structured Logging Performance Impact
**Severity:** Low  
**Category:** Operational  
**Owner:** Backend Lead  
**Impact:** Slight performance degradation  
**Probability:** Low (JSON encoding is fast)  
**Action:**
- Benchmark before/after
- Use async logging
- Monitor log volume

**Mitigation Status:** Planned (Sprint 2)

---

### R14: Lift-Shift Regressions
**Severity:** Low  
**Category:** Technical  
**Owner:** Backend Lead  
**Impact:** Unexpected behavior changes  
**Probability:** Very Low (no code changes)  
**Action:**
- Run full test suite after lift-shift
- Verify no logic changes in Git diff
- Manual smoke test

**Mitigation Status:** Planned (Sprint 2)

---

### R15: E2E Test Flakiness
**Severity:** Low  
**Category:** Quality  
**Owner:** QA Lead  
**Impact:** False failures, wasted time  
**Probability:** Medium (common with E2E tests)  
**Action:**
- Use explicit waits (not sleep)
- Retry flaky tests (max 3 times)
- Isolate test data

**Mitigation Status:** Planned (Sprint 5)

---

## Risk Mitigation Summary

| Severity | Count | Mitigated | In Progress | Planned |
|----------|-------|-----------|-------------|---------|
| **High** | 5 | 0 | 1 | 4 |
| **Medium** | 7 | 0 | 0 | 7 |
| **Low** | 3 | 0 | 0 | 3 |
| **Total** | 15 | 0 | 1 | 14 |

---

## Top 3 Risks (by Impact × Probability)

1. **R2: ChatOrchestrator Complexity** (High × Medium = Critical)
2. **R5: Load Test Failures** (High × Medium = Critical)
3. **R7: Circuit Breaker Misconfiguration** (Medium × Medium = High)

**Recommendation:** Prioritize R2 and R5 mitigation in Sprint 6

---

**Next:** See token-spend-forecast.md for AI transformation cost estimates
