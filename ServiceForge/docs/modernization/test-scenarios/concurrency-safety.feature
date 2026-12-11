Feature: Concurrency Safety
  As a system
  I want to prevent race conditions and deadlocks
  So that data integrity is maintained

  Background:
    Given E1 baseline test "AC-F2-UC2.4-2" exists
    And E2 system is running

  Scenario: Concurrent reservations prevent overselling
    Given part "FILTER-001" has 10 units on hand
    When 5 concurrent requests reserve 3 units each
    Then only 3 reservations should succeed
    And total reserved quantity should be 9 units
    And 2 requests should fail with "insufficient stock"

  Scenario: Batch reservations prevent deadlocks
    Given part "FILTER-001" has 10 units on hand
    And part "BELT-002" has 10 units on hand
    When 2 concurrent batch requests reserve both parts in different order
    Then both batch requests should complete
    And no deadlock should occur
    And parts should be locked in alphabetical order

  Scenario: Virtual threads handle high concurrency
    Given 100 concurrent requests to GET /api/technicians
    When all requests are sent simultaneously
    Then all requests should complete within 5 seconds
    And no thread pool exhaustion should occur
