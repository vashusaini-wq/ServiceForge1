Feature: MCP Tool Integration
  As an AI agent
  I want to query backend data via MCP tools
  So that I can assist dispatchers

  Background:
    Given the MCP server is running
    And the backend API is available

  Scenario: Get technician availability
    Given job 1 exists
    And technician 1 has no conflicts
    When I call get_technician_availability with jobId=1, technicianId=1
    Then I should receive available=true
    And the response should include technician details

  Scenario: Get part stock
    Given job 1 exists
    And part "FILTER-001" has 10 units on hand with 2 reserved
    When I call get_part_stock with jobId=1, sku="FILTER-001"
    Then I should receive onHandQuantity=10
    And availableQuantity=8

  Scenario: Reserve part with confirmation guard
    Given job 1 exists
    And part "FILTER-001" has sufficient stock
    When I call reserve_part_for_job with confirmed=true
    Then the reservation should be created
    And the backend should receive the request

  Scenario: Reject reservation without confirmation
    When I call reserve_part_for_job with confirmed=false
    Then the request should be rejected
    And no backend call should be made

  Scenario: Retry on transient failure
    Given the backend returns 503 Service Unavailable
    When I call get_part_stock
    Then the MCP server should retry 3 times
    And use exponential backoff (1s, 2s, 4s)
