Feature: Frontend React Components
  As a user
  I want the React frontend to work identically to Angular
  So that I have a seamless experience

  Background:
    Given E2 React frontend is running on http://localhost:5173
    And E2 backend is running on http://localhost:8080

  Scenario: Technician calendar loads
    When I navigate to "/"
    Then I should see the technician selector
    And I should see the calendar view
    And the page should load in less than 2 seconds

  Scenario: Book job via React form
    Given I select technician "Alex Rivera"
    When I click on date "2026-12-10"
    And I fill in customer name "Acme Corp"
    And I fill in start time "09:00"
    And I fill in end time "11:00"
    And I click "Book Job"
    Then I should see success message
    And the job should appear in the calendar
    And the form should reset

  Scenario: Chat interface sends message
    When I navigate to "/chat"
    And I type "What parts are available?"
    And I press Enter
    Then I should see my message in the chat
    And I should see assistant response within 5 seconds

  Scenario: Chat interface confirms proposal
    Given I have a pending proposal in chat
    When I click "Confirm"
    Then I should see confirmation message
    And the proposal should disappear
    And the reservation should be created

  Scenario: HMR updates component instantly
    Given I am running "npm run dev"
    When I edit "TechnicianCalendar.tsx"
    Then the browser should update in less than 100ms
    And the component state should be preserved
