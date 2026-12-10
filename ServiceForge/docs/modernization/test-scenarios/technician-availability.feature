Feature: Technician Availability Management
  As a dispatcher
  I want to check technician availability and book jobs
  So that I can schedule work without conflicts

  Background:
    Given the system has technicians in the database
    And technician "Alex Rivera" has id 1

  Scenario: List all technicians
    When I request the list of all technicians
    Then I should receive all technicians with id, name, and region
    And the list should be sorted by id

  Scenario: Get available time slots with no conflicts
    Given technician 1 has no scheduled jobs
    When I request available slots for 2026-12-10 09:00 to 17:00
    Then I should receive the full time range as available

  Scenario: Get available time slots with existing job
    Given technician 1 has a job from 09:00 to 11:00
    When I request available slots for 2026-12-10 08:00 to 18:00
    Then I should receive slots excluding [09:00, 11:45)
    And the travel buffer should be 45 minutes

  Scenario: Book job without conflict
    Given technician 1 has no conflicting jobs
    When I book a job for "Acme Corp" from 09:00 to 11:00
    Then the job should be created with status SCHEDULED
    And the job should appear in the technician's job list

  Scenario: Reject booking with time conflict
    Given technician 1 has a job from 09:00 to 11:00
    When I attempt to book a job from 10:00 to 12:00
    Then the booking should be rejected with 409 Conflict
    And no new job should be created
