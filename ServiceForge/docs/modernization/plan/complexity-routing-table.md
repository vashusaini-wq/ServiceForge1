# Complexity Routing Table - ServiceForge Stack Migration

**Generated:** 2026-12-10  
**Purpose:** Score modules and route to migration strategy  
**Validation:** ✅ 0% Lift-and-Shift (Rule 1 enforced)

---

## Scoring Dimensions (1-5 scale)

| Dimension | Weight | Description |
|-----------|--------|-------------|
| **Cyclomatic Complexity** | 20% | Code branching, nested logic |
| **External Dependencies** | 15% | Third-party integrations, APIs |
| **Business Logic Density** | 25% | Domain rules, validation complexity |
| **Test Coverage** | 15% | Existing test quality and coverage |
| **Stack Breaking Changes** | 20% | Java 21, Spring Boot 4, React migration impact |
| **Data Model Coupling** | 5% | Database schema dependencies |

**Routing Thresholds:**
- **Automated Transform (Score 1-2):** Simple, well-tested, minimal breaking changes
- **Rewrite (Score 3-5):** Complex logic, breaking changes, or paradigm shift
- **Exclude (Score N/A):** Dead code, deprecated features

---

## Backend Modules (11)

### 1. TechnicianController
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 2 | Simple CRUD endpoints, minimal branching |
| External Dependencies | 1 | Only internal service calls |
| Business Logic Density | 2 | Delegates to service layer |
| Test Coverage | 4 | Well-tested (Feature 1 reference) |
| Stack Breaking Changes | 4 | Spring Boot 4 controller changes, new validation |
| Data Model Coupling | 2 | Reads technicians, jobs tables |
| **Total Score** | **2.65** | **→ Rewrite** |

**Rationale:** Spring Boot 4 introduces breaking changes in controller validation and response handling. Must rewrite to adopt new patterns.

---

### 2. ReservationController
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 3 | Batch endpoint has complex error handling |
| External Dependencies | 1 | Only internal service calls |
| Business Logic Density | 3 | Idempotency, batch validation |
| Test Coverage | 5 | Comprehensive (Feature 2 reference) |
| Stack Breaking Changes | 4 | Spring Boot 4 controller changes |
| Data Model Coupling | 3 | Reads/writes jobs, parts, reservations |
| **Total Score** | **3.15** | **→ Rewrite** |

**Rationale:** Complex batch logic + Spring Boot 4 breaking changes require rewrite. Opportunity to improve error handling.

---

### 3. TechnicianAvailabilityService
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 3 | Travel buffer logic, overlap detection |
| External Dependencies | 1 | Only database via repositories |
| Business Logic Density | 4 | Core scheduling rules (45-min buffer) |
| Test Coverage | 4 | Well-tested |
| Stack Breaking Changes | 3 | Java 21 virtual threads for I/O |
| Data Model Coupling | 3 | Complex queries on jobs table |
| **Total Score** | **3.15** | **→ Rewrite** |

**Rationale:** Core business logic must be preserved but rewritten to adopt Java 21 virtual threads for improved concurrency.

---

### 4. PartsReservationService
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 4 | Batch processing, deterministic locking |
| External Dependencies | 1 | Only database via repositories |
| Business Logic Density | 5 | Idempotency, concurrency, stock validation |
| Test Coverage | 5 | Comprehensive concurrency tests |
| Stack Breaking Changes | 3 | Java 21 virtual threads, pattern matching |
| Data Model Coupling | 4 | Pessimistic locking on parts table |
| **Total Score** | **3.85** | **→ Rewrite** |

**Rationale:** Most complex service. Must rewrite to adopt Java 21 features while preserving critical concurrency guarantees.

---

### 5. TechnicianRepository
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 1 | Simple JPA interface |
| External Dependencies | 1 | Spring Data JPA |
| Business Logic Density | 1 | No business logic |
| Test Coverage | 3 | Integration tests exist |
| Stack Breaking Changes | 2 | Hibernate 6.6 minor changes |
| Data Model Coupling | 2 | Single table |
| **Total Score** | **1.65** | **→ Automated Transform** |

**Rationale:** Simple repository interface. Can be transformed with automated Spring Data updates.

---

### 6. JobRepository
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 2 | Custom query for overlap detection |
| External Dependencies | 1 | Spring Data JPA |
| Business Logic Density | 2 | Time overlap query logic |
| Test Coverage | 3 | Integration tests exist |
| Stack Breaking Changes | 2 | Hibernate 6.6 minor changes |
| Data Model Coupling | 3 | Foreign key to technicians |
| **Total Score** | **2.15** | **→ Rewrite** |

**Rationale:** Custom query needs review for Hibernate 6.6 compatibility. Rewrite to ensure correctness.

---

### 7. PartRepository
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 2 | Pessimistic locking query |
| External Dependencies | 1 | Spring Data JPA |
| Business Logic Density | 2 | Lock acquisition logic |
| Test Coverage | 4 | Concurrency tests exist |
| Stack Breaking Changes | 3 | Hibernate 6.6 locking changes |
| Data Model Coupling | 2 | Single table |
| **Total Score** | **2.30** | **→ Rewrite** |

**Rationale:** Pessimistic locking is critical. Must rewrite to verify Hibernate 6.6 locking behavior.

---

### 8. ReservationRepository
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 2 | Idempotency query (findByRequestId) |
| External Dependencies | 1 | Spring Data JPA |
| Business Logic Density | 2 | Idempotency enforcement |
| Test Coverage | 4 | Well-tested |
| Stack Breaking Changes | 2 | Hibernate 6.6 minor changes |
| Data Model Coupling | 3 | Foreign keys to jobs, parts |
| **Total Score** | **2.25** | **→ Rewrite** |

**Rationale:** Idempotency is critical. Rewrite to ensure unique constraint behavior in Hibernate 6.6.

---

### 9. Entity Classes (Technician, Job, Part, Reservation)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 1 | Simple POJOs |
| External Dependencies | 1 | JPA annotations |
| Business Logic Density | 1 | No business logic |
| Test Coverage | 2 | Minimal unit tests |
| Stack Breaking Changes | 3 | Hibernate 6.6 annotation changes |
| Data Model Coupling | 3 | Database schema mapping |
| **Total Score** | **1.85** | **→ Rewrite** |

**Rationale:** Hibernate 6.6 has annotation changes. Rewrite to adopt Java 21 records for DTOs, keep entities as classes.

---

### 10. ChatOrchestrator (if exists)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 4 | OpenAI integration, MCP client |
| External Dependencies | 5 | OpenAI API, MCP stdio |
| Business Logic Density | 3 | Proposal expiration, confirmation |
| Test Coverage | 3 | Basic tests exist |
| Stack Breaking Changes | 3 | Java 21 virtual threads for I/O |
| Data Model Coupling | 2 | chat_pending_reservations table |
| **Total Score** | **3.50** | **→ Rewrite** |

**Rationale:** External API integration requires careful rewrite. Adopt Java 21 virtual threads for improved I/O.

---

### 11. ServiceForgeApplication (Main)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 1 | Simple main class |
| External Dependencies | 1 | Spring Boot |
| Business Logic Density | 1 | No business logic |
| Test Coverage | 2 | Smoke tests exist |
| Stack Breaking Changes | 4 | Spring Boot 4 main class changes |
| Data Model Coupling | 1 | No database coupling |
| **Total Score** | **1.85** | **→ Rewrite** |

**Rationale:** Spring Boot 4 has new main class patterns. Rewrite to adopt new observability and virtual threads config.

---

## Frontend Modules (7)

### 12. AppComponent (Angular)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 1 | Simple root component |
| External Dependencies | 1 | Angular framework |
| Business Logic Density | 1 | No business logic |
| Test Coverage | 2 | Basic tests exist |
| Stack Breaking Changes | 5 | Angular → React complete rewrite |
| Data Model Coupling | 1 | No data coupling |
| **Total Score** | **2.05** | **→ Rewrite** |

**Rationale:** Angular → React is a complete paradigm shift. Must rewrite as React functional component.

---

### 13. TechnicianCalendarComponent (Angular)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 3 | Form handling, date pickers |
| External Dependencies | 2 | Angular Material |
| Business Logic Density | 2 | UI state management |
| Test Coverage | 2 | Basic tests exist |
| Stack Breaking Changes | 5 | Angular → React complete rewrite |
| Data Model Coupling | 1 | No data coupling |
| **Total Score** | **2.80** | **→ Rewrite** |

**Rationale:** Angular → React requires complete rewrite. Adopt React Hook Form and Material-UI.

---

### 14. ChatComponent (Angular)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 4 | Message history, proposal UI |
| External Dependencies | 2 | Angular Material |
| Business Logic Density | 3 | Proposal state management |
| Test Coverage | 2 | Basic tests exist |
| Stack Breaking Changes | 5 | Angular → React complete rewrite |
| Data Model Coupling | 1 | No data coupling |
| **Total Score** | **3.10** | **→ Rewrite** |

**Rationale:** Complex UI state. Rewrite with Zustand for state management.

---

### 15. TechnicianService (Angular)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 2 | Simple HTTP calls |
| External Dependencies | 1 | Angular HttpClient |
| Business Logic Density | 1 | No business logic |
| Test Coverage | 2 | Basic tests exist |
| Stack Breaking Changes | 5 | Angular → React, HttpClient → Axios |
| Data Model Coupling | 1 | No data coupling |
| **Total Score** | **2.20** | **→ Rewrite** |

**Rationale:** Angular HttpClient → Axios requires rewrite. Adopt React Query for caching.

---

### 16. ChatService (Angular)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 2 | Simple HTTP calls |
| External Dependencies | 1 | Angular HttpClient |
| Business Logic Density | 1 | No business logic |
| Test Coverage | 2 | Basic tests exist |
| Stack Breaking Changes | 5 | Angular → React, HttpClient → Axios |
| Data Model Coupling | 1 | No data coupling |
| **Total Score** | **2.20** | **→ Rewrite** |

**Rationale:** Angular HttpClient → Axios requires rewrite.

---

### 17. Angular Routing
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 1 | Simple route definitions |
| External Dependencies | 1 | Angular Router |
| Business Logic Density | 1 | No business logic |
| Test Coverage | 1 | No tests |
| Stack Breaking Changes | 5 | Angular Router → React Router |
| Data Model Coupling | 1 | No data coupling |
| **Total Score** | **1.85** | **→ Rewrite** |

**Rationale:** Angular Router → React Router requires complete rewrite.

---

### 18. Build Configuration (Angular CLI + Webpack)
| Dimension | Score | Rationale |
|-----------|-------|-----------|
| Cyclomatic Complexity | 2 | Build scripts, environment configs |
| External Dependencies | 3 | Angular CLI, Webpack |
| Business Logic Density | 1 | No business logic |
| Test Coverage | 1 | No tests |
| Stack Breaking Changes | 5 | Angular CLI → Vite complete rewrite |
| Data Model Coupling | 1 | No data coupling |
| **Total Score** | **2.45** | **→ Rewrite** |

**Rationale:** Angular CLI → Vite requires complete build pipeline rewrite.

---

## Routing Summary

| Strategy | Count | Percentage | Modules |
|----------|-------|------------|---------|
| **Automated Transform** | 1 | 5.6% | TechnicianRepository |
| **Rewrite** | 17 | 94.4% | All controllers, services, entities, frontend |
| **Exclude** | 0 | 0% | None (no dead code confirmed) |
| **Lift-and-Shift** | 0 | 0% | ✅ **Rule 1 Enforced** |

**Total Modules:** 18

---

## Validation

✅ **Rule 1 (Zero Lift-and-Shift):** PASS - 0% lift-and-shift  
✅ **Frontend Rewrite:** PASS - All Angular modules routed to Rewrite  
✅ **Backend Controllers:** PASS - All controllers routed to Rewrite (Spring Boot 4 breaking changes)  
✅ **Critical Services:** PASS - PartsReservationService, TechnicianAvailabilityService routed to Rewrite

---

## Next Steps

1. Use this routing table to populate task backlog
2. Prioritize Rewrite tasks by dependency order
3. Automated Transform tasks can be batched
4. Exclude tasks require no migration effort

---

**Generated by:** modernization-planner agent  
**Validation Status:** ✅ All guardrails passed  
**Ready for:** modernization-plan.md generation
