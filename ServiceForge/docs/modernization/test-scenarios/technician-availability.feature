Feature: Technician Availability
  As a dispatcher
  I want to check technician availability and book jobs
  So that I can schedule work without conflicts

  Background:
    Given E1 baseline test "AC-F1-UC1.1-1" exists
    And E2 system is running

  Scenario: List all technicians
    When I request GET /api/technicians
    Then the response status should be 200
    And the response should match E1 baseline "AC-F1-UC1.1-1"
    And the response should contain technician list

  Scenario: Get technician's jobs
    Given technician with id 1 exists
    When I request GET /api/technicians/1/jobs
    Then the response status should be 200
    And the response should match E1 baseline "AC-F1-UC1.2-1"
    And the response should contain job list sorted by start time

  Scenario: Get available time slots
    Given technician with id 1 exists
    And technician has job from "2026-12-10T09:00:00" to "2026-12-10T11:00:00"
    When I request GET /api/technicians/availability?technicianId=1&startTime=2026-12-10T08:00:00&endTime=2026-12-10T17:00:00
    Then the response status should be 200
    And the response should match E1 baseline "AC-F1-UC1.3-1"
    And the response should exclude interval "2026-12-10T09:00:00" to "2026-12-10T11:45:00"

  Scenario: Book job successfully
    Given technician with id 1 exists
    And technician has no jobs
    When I request POST /api/technicians/1/jobs with body:
      """
      {
        "customerName": "Acme Corp",
        "startTime": "2026-12-10T09:00:00",
        "endTime": "2026-12-10T11:00:00"
      }
      """
    Then the response status should be 201
    And the response should match E1 baseline "AC-F1-UC1.4-1"
    And the job should be stored in database

  Scenario: Book job with conflict
    Given technician with id 1 exists
    And technician has job from "2026-12-10T09:00:00" to "2026-12-10T11:00:00"
    When I request POST /api/technicians/1/jobs with body:
      """
      {
        "customerName": "Beta Inc",
        "startTime": "2026-12-10T10:00:00",
        "endTime": "2026-12-10T12:00:00"
      }
      """
    Then the response status should be 409
    And the response should match E1 baseline "AC-F1-UC1.4-2"
    And the error message should contain "conflict"
