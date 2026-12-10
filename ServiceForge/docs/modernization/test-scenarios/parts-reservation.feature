Feature: Parts Reservation
  As a dispatcher
  I want to reserve parts for scheduled jobs
  So that technicians have the parts they need

  Background:
    Given E1 baseline test "AC-F2-UC2.3-1" exists
    And E2 system is running
    And job with id 1 exists with status SCHEDULED

  Scenario: Reserve part with sufficient stock
    Given part "FILTER-001" has 10 units on hand
    And part "FILTER-001" has 0 units reserved
    When I request POST /api/jobs/1/reservations with body:
      """
      {
        "partId": "FILTER-001",
        "quantity": 2,
        "requestId": "req-123"
      }
      """
    Then the response status should be 201
    And the response should match E1 baseline "AC-F2-UC2.3-1"
    And the reservation should be stored in database
    And part "FILTER-001" should have 8 units available

  Scenario: Reserve part with insufficient stock
    Given part "FILTER-001" has 10 units on hand
    And part "FILTER-001" has 9 units reserved
    When I request POST /api/jobs/1/reservations with body:
      """
      {
        "partId": "FILTER-001",
        "quantity": 2,
        "requestId": "req-124"
      }
      """
    Then the response status should be 400
    And the response should match E1 baseline "AC-F2-UC2.3-2"
    And the error message should contain "insufficient stock"

  Scenario: Idempotent reservation
    Given part "FILTER-001" has 10 units on hand
    And reservation exists with requestId "req-125"
    When I request POST /api/jobs/1/reservations with body:
      """
      {
        "partId": "FILTER-001",
        "quantity": 2,
        "requestId": "req-125"
      }
      """
    Then the response status should be 201
    And the response should match E1 baseline "AC-F2-UC2.3-3"
    And the response should return existing reservation

  Scenario: Batch reserve multiple parts
    Given part "FILTER-001" has 10 units on hand
    And part "BELT-002" has 5 units on hand
    When I request POST /api/jobs/1/reservations/batch with body:
      """
      {
        "lines": [
          {"partId": "FILTER-001", "quantity": 2, "requestId": "req-126"},
          {"partId": "BELT-002", "quantity": 1, "requestId": "req-127"}
        ]
      }
      """
    Then the response status should be 200
    And the response should match E1 baseline "AC-F2-UC2.4-1"
    And both reservations should be stored in database

  Scenario: Batch reserve with partial success
    Given part "FILTER-001" has 10 units on hand
    And part "BELT-002" has 0 units on hand
    When I request POST /api/jobs/1/reservations/batch with body:
      """
      {
        "lines": [
          {"partId": "FILTER-001", "quantity": 2, "requestId": "req-128"},
          {"partId": "BELT-002", "quantity": 1, "requestId": "req-129"}
        ]
      }
      """
    Then the response status should be 200
    And the response should match E1 baseline "AC-F2-UC2.4-2"
    And only "FILTER-001" reservation should be stored
