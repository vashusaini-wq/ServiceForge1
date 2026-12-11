Feature: Equivalence Validation
  As a QA engineer
  I want to verify E2 behaves identically to E1
  So that no regressions are introduced

  Background:
    Given E1 system is running on http://localhost:8080 (Angular + Spring Boot 3)
    And E2 system is running on http://localhost:8081 (React + Spring Boot 4)
    And equivalence harness is configured

  Scenario: All E1 regression tests pass on E2
    When I run equivalence harness with E1 baseline tests
    Then all 61 E1 tests should pass on E2
    And response schemas should match
    And response values should match (ignoring timestamps, IDs)

  Scenario: Technician availability equivalence
    Given E1 baseline test "AC-F1-UC1.3-1"
    When I send identical request to E1 and E2
    Then E1 response should equal E2 response
    And available time slots should match exactly

  Scenario: Parts reservation equivalence
    Given E1 baseline test "AC-F2-UC2.3-1"
    When I send identical request to E1 and E2
    Then E1 response should equal E2 response
    And reservation IDs should be different (UUID)
    And all other fields should match

  Scenario: Chat turn equivalence
    Given E1 baseline test "AC-F3-UC3.1-1"
    When I send identical request to E1 and E2
    Then E1 response should equal E2 response
    And assistant messages should be semantically equivalent

  Scenario: Error response equivalence
    Given E1 baseline test "AC-F1-UC1.4-2" (conflict error)
    When I send identical request to E1 and E2
    Then E1 error status should equal E2 error status
    And E1 error message should equal E2 error message
