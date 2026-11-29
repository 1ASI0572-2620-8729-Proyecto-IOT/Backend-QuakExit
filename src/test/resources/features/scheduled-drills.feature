@F03
Feature: Scheduled condominium evacuation drills
  As a building administrator
  I want to schedule automatic evacuation drills for specific dates across the condominium
  So that evacuation readiness is periodically verified for all residents

  Scenario: Schedule future condominium evacuation drill
    Given an authenticated B2B_SUPERVISOR
    When the supervisor submits a drill scheduled for a future date and time
    Then the system responds with status 201 and confirms the scheduled drill

  Scenario: Reject drill scheduled in the past
    Given an authenticated B2B_SUPERVISOR
    When the supervisor submits a drill with a past date
    Then the system responds with status 400 with an invalid date warning
