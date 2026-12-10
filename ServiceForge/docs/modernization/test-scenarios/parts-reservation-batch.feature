Feature: Parts Reservation (Batch)
  As an AI agent
  I want to reserve multiple parts atomically
  So that I can fulfill complex requests efficiently

  Background:
    Given job 1 exists with status SCHEDULED
    And part "FILTER-001" has 10 units on hand
    And part "BELT-002" has 5 units on hand

  Scenario: Reserve all parts successfully
    When I submit a batch reservation for:
      | partId      | quantity | requestId |
      | FILTER-001  | 2        | req-123   |
      | BELT-002    | 1        | req-124   |
    Then all reservations should be created
    And all outcomes should be RESERVED
    And all lines should have reservationId

  Scenario: Handle partial success
    Given part "BELT-002" has 5 units reserved
    When I submit a batch reservation for:
      | partId      | quantity | requestId |
      | FILTER-001  | 2        | req-123   |
      | BELT-002    | 3        | req-124   |
    Then "FILTER-001" should be RESERVED
    And "BELT-002" should be INSUFFICIENT_STOCK
    And "BELT-002" should have shortQuantity = 3

  Scenario: Prevent deadlocks with overlapping parts
    Given two users submit batch reservations simultaneously
    And user A requests [FILTER-001, BELT-002]
    And user B requests [BELT-002, FILTER-001]
    When both requests are processed
    Then both requests should complete without deadlock
    And parts should be locked in alphabetical order
