# Modernization Risk Register

**Project:** Stack Migration (Java 21 + Spring Boot 4 + React)  
**Risk Level:** HIGH  
**Last Updated:** 2026-12-10

---

## Critical Risks

### R1: Complete Frontend Rewrite Failure
**Category:** Technical  
**Severity:** CRITICAL  
**Probability:** Medium (30%)  
**Impact:** Project failure, 6-month delay  
**Mitigation:**
- Incremental migration (feature-by-feature)
- Behavioral equivalence testing after each feature
- Keep Angular running in parallel during migration
- Rollback plan: revert to Angular if React fails

### R2: Spring Boot 3→4 Breaking Changes
**Category:** Technical  
**Severity:** HIGH  
**Probability:** High (60%)  
**Impact:** 4-week delay, security vulnerabilities  
**Mitigation:**
- Comprehensive ADR-STACK-002 documentation
- Dedicated sprint for breaking change fixes
- Security config migration first (Sprint 1)
- Automated tests for all endpoints

### R3: Java 21 Virtual Threads Adoption Issues
**Category:** Technical  
**Severity:** MEDIUM  
**Probability:** Medium (40%)  
**Impact:** Performance degradation, 2-week delay  
**Mitigation:**
- Opt-in approach (not mandatory)
- Performance benchmarks before/after
- Fallback to traditional threads if issues arise

---

## High Risks

### R4: Timeline Underestimation
**Category:** Schedule  
**Severity:** HIGH  
**Probability:** High (70%)  
**Impact:** 4-8 week delay  
**Mitigation:**
- 20-24 week baseline (not 12 weeks)
- 20% buffer built into estimates
- Weekly progress tracking
- Early escalation if slippage detected

### R5: React State Management Complexity
**Category:** Technical  
**Severity:** HIGH  
**Probability:** Medium (50%)  
**Impact:** Poor UX, 3-week delay  
**Mitigation:**
- Choose Zustand (simpler than Redux)
- Centralized state management patterns
- Code review for state management
- Refactor if complexity grows

### R6: Behavioral Equivalence Test Gaps
**Category:** Quality  
**Severity:** HIGH  
**Probability:** Medium (40%)  
**Impact:** Regressions in production  
**Mitigation:**
- Equivalence harness (E1 baseline vs E2 target)
- Automated comparison tests
- Manual QA for critical flows
- Staged rollout (canary deployment)

### R7: Team React Experience Gap
**Category:** Resource  
**Severity:** HIGH  
**Probability:** High (80%)  
**Impact:** Slow velocity, quality issues  
**Mitigation:**
- 1-week React training before Sprint 5
- Pair programming (experienced + learning)
- Code review by React expert
- External consultant if needed

---

## Medium Risks

### R8: Database Migration Issues
**Category:** Technical  
**Severity:** MEDIUM  
**Probability:** Low (20%)  
**Impact:** Data loss, 1-week delay  
**Mitigation:**
- PostgreSQL 15→16 is minor upgrade
- Full backup before migration
- Test migration on staging first
- Rollback script ready

### R9: Build Tool Migration (npm → Vite)
**Category:** Technical  
**Severity:** MEDIUM  
**Probability:** Medium (30%)  
**Impact:** Build failures, 1-week delay  
**Mitigation:**
- Vite has excellent Angular→React migration docs
- Incremental migration (keep npm scripts initially)
- Automated build tests
- Rollback to Webpack if Vite fails

### R10: MCP Server Node 18→20 Upgrade
**Category:** Technical  
**Severity:** MEDIUM  
**Probability:** Low (15%)  
**Impact:** MCP integration broken, 3-day delay  
**Mitigation:**
- Node 20 is backward compatible
- Test MCP endpoints after upgrade
- Keep Node 18 container as fallback

### R11: Third-Party Library Compatibility
**Category:** Technical  
**Severity:** MEDIUM  
**Probability:** Medium (40%)  
**Impact:** Feature gaps, 2-week delay  
**Mitigation:**
- Audit all dependencies before migration
- Find React equivalents for Angular libraries
- Budget time for custom implementations

### R12: CI/CD Pipeline Reconfiguration
**Category:** Technical  
**Severity:** MEDIUM  
**Probability:** Medium (35%)  
**Impact:** Deployment delays, 1-week delay  
**Mitigation:**
- Update GitHub Actions for Vite builds
- Separate pipelines for backend/frontend
- Test pipeline on feature branch first

---

## Low Risks

### R13: Documentation Drift
**Category:** Quality  
**Severity:** LOW  
**Probability:** High (90%)  
**Impact:** Maintenance issues  
**Mitigation:**
- Update docs in same PR as code changes
- Automated doc generation where possible
- Quarterly doc review

### R14: Performance Regression
**Category:** Technical  
**Severity:** LOW  
**Probability:** Low (10%)  
**Impact:** User complaints  
**Mitigation:**
- Performance benchmarks (E1 baseline)
- Load testing before production
- React is generally faster than Angular

### R15: Security Vulnerability Introduction
**Category:** Technical  
**Severity:** MEDIUM  
**Probability:** Low (20%)  
**Impact:** Security incident  
**Mitigation:**
- npm audit on every build
- Dependabot alerts enabled
- Security review before production

---

## Risk Summary

| Severity | Count | Top Mitigation |
|----------|-------|----------------|
| CRITICAL | 1 | Incremental migration + rollback plan |
| HIGH | 6 | Training, testing, buffer time |
| MEDIUM | 7 | Backward compatibility, staging tests |
| LOW | 2 | Documentation, monitoring |

**Overall Risk Level:** HIGH (justified by complete rewrite scope)

---

**Review Cadence:** Weekly during sprints, daily during critical phases
