Feature: Chat Interface
  As a dispatcher
  I want to reserve parts through natural language chat
  So that I can work more efficiently

  Background:
    Given the chat interface is available
    And job 1 exists with status SCHEDULED
    And part "FILTER-001" has 10 units on hand

  Scenario: Simple query without reservation intent
    When I send message "What parts are available?"
    Then I should receive a conversational response
    And no proposal should be generated
    And no reservation should be created

  Scenario: Reservation intent generates proposal
    When I send message "Reserve 2 air filters for job 1"
    Then I should receive a proposal
    And the proposal should include requestId, jobId, sku, quantity
    And the proposal should expire in 10 minutes
    And no actual reservation should be created yet

  Scenario: Confirm proposal successfully
    Given a pending proposal exists with requestId "prop-123"
    When I confirm the proposal
    Then the reservation should be created
    And the proposal status should be CONFIRMED
    And available stock should decrease

  Scenario: Reject expired proposal
    Given a pending proposal expired 5 minutes ago
    When I attempt to confirm the proposal
    Then the confirmation should be rejected with 400 Bad Request

  Scenario: Cancel pending proposal
    Given a pending proposal exists with requestId "prop-123"
    When I cancel the proposal
    Then the proposal status should be CANCELED
    And no reservation should be created
