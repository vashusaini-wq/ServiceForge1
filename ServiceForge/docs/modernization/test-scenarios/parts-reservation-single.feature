Feature: Parts Reservation (Single)
  As a dispatcher
  I want to reserve parts for scheduled jobs
  So that technicians have required materials

  Background:
    Given job 1 exists with status SCHEDULED
    And part "FILTER-001" has 10 units on hand
    And no existing reservations

  Scenario: Reserve part with sufficient stock
    When I reserve 2 units of "FILTER-001" for job 1 with requestId "req-123"
    Then the reservation should be created with status ACTIVE
    And available stock should decrease to 8 units
    And on-hand stock should remain 10 units

  Scenario: Reject reservation with insufficient stock
    Given part "FILTER-001" has 8 units reserved
    When I attempt to reserve 5 units of "FILTER-001" for job 1
    Then the reservation should be rejected with 400 Bad Request
    And no new reservation should be created

  Scenario: Handle idempotent request
    Given a reservation exists with requestId "req-123"
    When I submit the same requestId with identical payload
    Then the original reservation should be returned
    And no duplicate reservation should be created

  Scenario: Reject idempotent conflict
    Given a reservation exists with requestId "req-123" for 2 units
    When I submit the same requestId for 3 units
    Then the request should be rejected with 409 Conflict

  Scenario: Prevent overselling with concurrent requests
    Given part "FILTER-001" has 1 unit available
    When two users reserve 1 unit simultaneously
    Then only one reservation should succeed
    And the other should be rejected with 400 Bad Request
