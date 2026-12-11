# Target Test Strategy - React + Spring Boot 4 Migration

**Generated:** 2026-12-10  
**Purpose:** Comprehensive testing strategy for E2 migration  
**Scope:** Functional, NFR, Equivalence testing

---

## 1. Testing Principles

### 1.1 Core Principles
✅ **Equivalence-First:** E2 must behave identically to E1 (61 baseline tests)  
✅ **No Regressions:** All E1 functionality preserved  
✅ **Fast Feedback:** Tests run in < 5 minutes  
✅ **Automated:** All tests run in CI/CD pipeline  
✅ **Isolated:** Tests do not depend on each other  

### 1.2 Test Pyramid (Target)
```
        /\
       /  \      E2E Tests: 10 (10%)
      /    \     Playwright, full user flows
     /------\
    /        \   Integration Tests: 20 (20%)
   /          \  Testcontainers, API tests
  /------------\
 /              \ Unit Tests: 70 (70%)
/________________\ JUnit 5, Vitest, React Testing Library
```

---

## 2. Functional Testing

### 2.1 Backend Unit Tests (JUnit 5 + Mockito)

**Target:** 50 tests, 85% line coverage

**Test Files:**
- `TechnicianAvailabilityServiceTest.java` (20 tests)
- `PartsReservationServiceTest.java` (20 tests)
- `ChatOrchestratorTest.java` (10 tests)

**Test Categories:**
- Happy path (35%)
- Error handling (40%)
- Edge cases (25%)

**Tools:**
- JUnit 5 (test framework)
- Mockito (mocking)
- AssertJ (assertions)
- H2 (in-memory database for unit tests)

**Example Test:**
```java
@Test
void shouldReservePartWithSufficientStock() {
    // Given
    Part part = new Part("FILTER-001", "Air Filter", 10);
    when(partRepository.findByIdForUpdate("FILTER-001")).thenReturn(Optional.of(part));
    
    // When
    ReservationDTO result = service.reserve(1L, "FILTER-001", 2, "req-123");
    
    // Then
    assertThat(result.quantity()).isEqualTo(2);
    verify(reservationRepository).save(any(Reservation.class));
}
```

---

### 2.2 Backend Integration Tests (Testcontainers)

**Target:** 15 tests, PostgreSQL 16

**Test Files:**
- `TechnicianAvailabilityIntegrationTest.java` (5 tests)
- `PartsReservationIntegrationTest.java` (7 tests)
- `ChatOrchestratorIntegrationTest.java` (3 tests)

**Test Categories:**
- Database transactions (40%)
- Concurrency (40%)
- API contracts (20%)

**Tools:**
- Testcontainers (PostgreSQL 16 container)
- Spring Boot Test (`@SpringBootTest`)
- RestAssured (API testing)

**Example Test:**
```java
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Testcontainers
class PartsReservationIntegrationTest {
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");
    
    @Test
    void shouldPreventOverselling() throws InterruptedException {
        // Given: 10 units on hand
        // When: 5 concurrent requests for 3 units each
        // Then: Only 3 reservations succeed
    }
}
```

---

### 2.3 Frontend Unit Tests (Vitest + React Testing Library)

**Target:** 20 tests, 70% line coverage

**Test Files:**
- `TechnicianCalendar.test.tsx` (7 tests)
- `Chat.test.tsx` (7 tests)
- `useTechnicians.test.ts` (3 tests)
- `useChatTurn.test.ts` (3 tests)

**Test Categories:**
- Component rendering (40%)
- User interactions (40%)
- State management (20%)

**Tools:**
- Vitest (test framework)
- React Testing Library (component testing)
- MSW (API mocking)

**Example Test:**
```typescript
test('books job successfully', async () => {
  render(<TechnicianCalendar />);
  
  // Select technician
  await userEvent.selectOptions(screen.getByLabelText('Technician'), '1');
  
  // Fill form
  await userEvent.type(screen.getByLabelText('Customer Name'), 'Acme Corp');
  await userEvent.type(screen.getByLabelText('Start Time'), '09:00');
  await userEvent.type(screen.getByLabelText('End Time'), '11:00');
  
  // Submit
  await userEvent.click(screen.getByText('Book Job'));
  
  // Assert
  expect(await screen.findByText('Job booked successfully')).toBeInTheDocument();
});
```

---

### 2.4 E2E Tests (Playwright)

**Target:** 10 tests, critical user flows

**Test Files:**
- `technician-availability.spec.ts` (4 tests)
- `parts-reservation.spec.ts` (3 tests)
- `chat-interface.spec.ts` (3 tests)

**Test Categories:**
- Happy path flows (60%)
- Error flows (40%)

**Tools:**
- Playwright (E2E framework)
- Testcontainers (backend + database)

**Example Test:**
```typescript
test('books job via React UI', async ({ page }) => {
  await page.goto('http://localhost:5173');
  
  // Select technician
  await page.selectOption('[data-testid="technician-selector"]', '1');
  
  // Click date
  await page.click('[data-date="2026-12-10"]');
  
  // Fill form
  await page.fill('[data-testid="customer-name"]', 'Acme Corp');
  await page.fill('[data-testid="start-time"]', '09:00');
  await page.fill('[data-testid="end-time"]', '11:00');
  
  // Submit
  await page.click('[data-testid="book-job-button"]');
  
  // Assert
  await expect(page.locator('[data-testid="success-message"]')).toBeVisible();
});
```

---

## 3. NFR Testing

### 3.1 Performance Testing

**Target:** Response time < 100ms (p95)

**Test Scenarios:**
- `GET /api/technicians` < 50ms (p95)
- `GET /api/technicians/{id}/jobs` < 100ms (p95)
- `POST /api/jobs/{jobId}/reservations` < 200ms (p95)
- `POST /api/chat/turn` < 5s (p95, includes OpenAI API)

**Tools:**
- JMeter (load testing)
- Gatling (performance testing)
- Micrometer (metrics)

**Load Profile:**
- 100 concurrent users
- 1000 requests/minute
- 5-minute duration

---

### 3.2 Concurrency Testing

**Target:** No race conditions, no deadlocks

**Test Scenarios:**
- Concurrent reservations (prevent overselling)
- Batch reservations (prevent deadlocks)
- Virtual threads (handle 1000+ concurrent requests)

**Tools:**
- JUnit 5 (parallel execution)
- Testcontainers (PostgreSQL 16)
- Java 21 virtual threads

**Example Test:**
```java
@Test
void shouldPreventOverselling() throws InterruptedException {
    // Given: 10 units on hand
    Part part = new Part("FILTER-001", "Air Filter", 10);
    partRepository.save(part);
    
    // When: 5 concurrent requests for 3 units each
    ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    List<Future<ReservationDTO>> futures = new ArrayList<>();
    for (int i = 0; i < 5; i++) {
        futures.add(executor.submit(() -> service.reserve(1L, "FILTER-001", 3, "req-" + UUID.randomUUID())));
    }
    
    // Then: Only 3 reservations succeed
    int successCount = 0;
    for (Future<ReservationDTO> future : futures) {
        try {
            future.get();
            successCount++;
        } catch (ExecutionException e) {
            // Expected: InsufficientStockException
        }
    }
    assertThat(successCount).isEqualTo(3);
}
```

---

### 3.3 Security Testing

**Target:** No new vulnerabilities

**Test Scenarios:**
- SQL injection (parameterized queries)
- XSS (React auto-escaping)
- CSRF (Spring Security)
- Secrets management (no hardcoded credentials)

**Tools:**
- OWASP ZAP (vulnerability scanning)
- Snyk (dependency scanning)
- SonarQube (static analysis)

---

## 4. Equivalence Testing

### 4.1 Equivalence Harness

**Purpose:** Verify E2 behaves identically to E1

**Architecture:**
```
E1 Baseline Tests (61 tests)
    ↓
Equivalence Harness
    ↓
E1 System (Angular + Spring Boot 3) ← Request
E2 System (React + Spring Boot 4)   ← Same Request
    ↓
Response Comparator
    ↓
Report (schema, values, errors)
```

**Comparison Rules:**
- Ignore: `id` (UUID), `createdAt` (timestamp)
- Compare: All other fields (exact match)
- Schema: Must match exactly

---

### 4.2 Equivalence Test Scenarios

**Test Files:**
- `equivalence-validation.feature` (7 scenarios)

**Test Categories:**
- API responses (60%)
- Error responses (30%)
- Edge cases (10%)

**Tools:**
- Cucumber (Gherkin scenarios)
- RestAssured (API testing)
- JSONAssert (JSON comparison)

**Example Test:**
```gherkin
Scenario: Technician availability equivalence
  Given E1 baseline test "AC-F1-UC1.3-1"
  When I send identical request to E1 and E2
  Then E1 response should equal E2 response
  And available time slots should match exactly
```

---

### 4.3 Equivalence Validation Steps

1. **Setup:** Start E1 and E2 systems (Testcontainers)
2. **Seed:** Load identical test data into both databases
3. **Execute:** Send identical requests to E1 and E2
4. **Compare:** Compare responses (schema, values, errors)
5. **Report:** Generate equivalence report (pass/fail)

---

## 5. Test Tooling

### 5.1 Backend Testing Stack

| Tool | Purpose | Version |
|------|---------|---------|
| **JUnit 5** | Test framework | 5.10+ |
| **Mockito** | Mocking | 5.x |
| **AssertJ** | Assertions | 3.x |
| **Testcontainers** | PostgreSQL 16 | 1.19+ |
| **RestAssured** | API testing | 5.x |
| **JaCoCo** | Coverage | 0.8.x |

---

### 5.2 Frontend Testing Stack

| Tool | Purpose | Version |
|------|---------|---------|
| **Vitest** | Test framework | 2.x |
| **React Testing Library** | Component testing | 16.x |
| **MSW** | API mocking | 2.x |
| **Playwright** | E2E testing | 1.x |
| **c8** | Coverage | 10.x |

---

### 5.3 CI/CD Integration

**Pipeline Stages:**
1. **Lint:** ESLint, Checkstyle (< 1 min)
2. **Unit Tests:** JUnit 5, Vitest (< 2 min)
3. **Integration Tests:** Testcontainers (< 3 min)
4. **E2E Tests:** Playwright (< 5 min)
5. **Equivalence Tests:** Harness (< 5 min)
6. **Coverage Report:** JaCoCo, c8 (< 1 min)

**Total Pipeline Time:** < 15 minutes

**Failure Policy:**
- Fail build on test failure
- Fail build on coverage drop (< 70%)
- Fail build on lint errors

---

## 6. Test Data Management

### 6.1 Test Data Strategy

**Approach:** Isolated test data per test

**Tools:**
- Flyway (schema migrations)
- Testcontainers (fresh database per test class)
- Test data builders (Faker, custom builders)

**Example Test Data Builder:**
```java
public class TechnicianBuilder {
    private Long id = 1L;
    private String name = "Alex Rivera";
    private String region = "North";
    
    public TechnicianBuilder withId(Long id) {
        this.id = id;
        return this;
    }
    
    public Technician build() {
        return new Technician(id, name, region);
    }
}
```

---

### 6.2 Test Data Cleanup

**Strategy:** Automatic cleanup after each test

**Tools:**
- `@Transactional` (rollback after test)
- Testcontainers (destroy container after test class)
- `@DirtiesContext` (reset Spring context)

---

## 7. Test Execution

### 7.1 Local Development

**Backend:**
```bash
# Run unit tests
mvn test

# Run integration tests
mvn verify

# Run with coverage
mvn test jacoco:report
```

**Frontend:**
```bash
# Run unit tests
npm run test

# Run with coverage
npm run test:coverage

# Run E2E tests
npm run test:e2e
```

---

### 7.2 CI/CD Pipeline

**GitHub Actions Workflow:**
```yaml
name: E2 Migration Tests

on: [push, pull_request]

jobs:
  backend-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
      - run: mvn verify
      - run: mvn jacoco:report
      
  frontend-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '20'
      - run: npm ci
      - run: npm run test:coverage
      - run: npm run test:e2e
      
  equivalence-tests:
    runs-on: ubuntu-latest
    needs: [backend-tests, frontend-tests]
    steps:
      - uses: actions/checkout@v4
      - run: docker compose up -d e1 e2
      - run: npm run test:equivalence
```

---

## 8. Test Metrics

### 8.1 Coverage Targets

| Layer | Target | Current (E1) | Gap |
|-------|--------|--------------|-----|
| **Backend Line** | 85% | 85% | ✅ 0% |
| **Backend Branch** | 70% | ❓ Unknown | ❓ Unknown |
| **Frontend Line** | 70% | 0% | ❌ 70% |
| **Frontend Branch** | 60% | 0% | ❌ 60% |

---

### 8.2 Quality Metrics

| Metric | Target | Measurement |
|--------|--------|-------------|
| **Test execution time** | < 5 min | CI/CD pipeline |
| **Test flakiness** | < 1% | Test retries |
| **Test maintainability** | High | Code review |
| **Test independence** | 100% | Parallel execution |

---

## 9. Test Reporting

### 9.1 Coverage Reports

**Backend:** JaCoCo HTML report (`target/site/jacoco/index.html`)  
**Frontend:** c8 HTML report (`coverage/index.html`)

---

### 9.2 Equivalence Reports

**Format:** JSON + HTML  
**Location:** `equivalence-reports/`  
**Contents:**
- Test name
- E1 response
- E2 response
- Differences (schema, values, errors)
- Pass/Fail status

---

## 10. Test Maintenance

### 10.1 Test Review Checklist

✅ Test is independent (no shared state)  
✅ Test is fast (< 1s for unit, < 10s for integration)  
✅ Test is readable (clear Given/When/Then)  
✅ Test is deterministic (no flakiness)  
✅ Test has clear assertions (no generic asserts)

---

### 10.2 Test Refactoring

**When to refactor:**
- Test is slow (> 10s)
- Test is flaky (> 1% failure rate)
- Test is hard to understand (> 50 lines)
- Test has duplicate setup (extract fixture)

---

## Conclusion

**Test Strategy Summary:**
- ✅ **100 total tests** (70 unit, 20 integration, 10 E2E)
- ✅ **Equivalence harness** (61 E1 baseline tests)
- ✅ **Fast feedback** (< 5 min pipeline)
- ✅ **High coverage** (85% backend, 70% frontend)
- ✅ **Automated** (CI/CD integration)

**Key Success Criteria:**
1. All 61 E1 baseline tests pass on E2
2. No regressions introduced
3. Coverage targets met (85% backend, 70% frontend)
4. Pipeline runs in < 15 minutes

---

**Deliverable:** Comprehensive test strategy for E2 migration  
**Validation:** ✅ All test types covered (functional, NFR, equivalence)  
**Validation:** ✅ All tools specified (JUnit 5, Vitest, Playwright, Testcontainers)
