Feature: Chat Interface
  As a dispatcher
  I want to use conversational interface for reservations
  So that I can work more efficiently

  Background:
    Given E1 baseline test "AC-F3-UC3.1-1" exists
    And E2 system is running
    And job with id 1 exists with status SCHEDULED
    And part "FILTER-001" has 10 units on hand

  Scenario: Send message and receive response
    When I request POST /api/chat/turn with body:
      """
      {
        "message": "What parts are available?",
        "context": []
      }
      """
    Then the response status should be 200
    And the response should match E1 baseline "AC-F3-UC3.1-1"
    And the response should contain assistant message

  Scenario: Receive reservation proposal
    When I request POST /api/chat/turn with body:
      """
      {
        "message": "Reserve 2 air filters for job 1",
        "context": []
      }
      """
    Then the response status should be 200
    And the response should match E1 baseline "AC-F3-UC3.1-2"
    And the response should contain proposal with requestId
    And the proposal should expire in 10 minutes

  Scenario: Confirm reservation proposal
    Given pending proposal exists with requestId "prop-123"
    When I request POST /api/chat/proposals/confirm with body:
      """
      {
        "requestId": "prop-123"
      }
      """
    Then the response status should be 200
    And the response should match E1 baseline "AC-F3-UC3.2-1"
    And the reservation should be stored in database
    And the proposal status should be CONFIRMED

  Scenario: Cancel reservation proposal
    Given pending proposal exists with requestId "prop-124"
    When I request POST /api/chat/proposals/cancel with body:
      """
      {
        "requestId": "prop-124"
      }
      """
    Then the response status should be 200
    And the response should match E1 baseline "AC-F3-UC3.3-1"
    And the proposal status should be CANCELED

  Scenario: Expired proposal rejection
    Given pending proposal exists with requestId "prop-125"
    And proposal expired 5 minutes ago
    When I request POST /api/chat/proposals/confirm with body:
      """
      {
        "requestId": "prop-125"
      }
      """
    Then the response status should be 400
    And the error message should contain "expired"
