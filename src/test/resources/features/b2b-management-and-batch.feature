@F04
Feature: B2B building dashboard and batch device provisioning
  As a real estate supervisor
  I want to monitor all building devices from a unified dashboard and onboard hubs via CSV
  So that I can certify and deliver smart seismic buildings efficiently

  Scenario: Supervisor accesses B2B building dashboard
    Given an authenticated user with role B2B_SUPERVISOR
    When the supervisor requests the building dashboard overview
    Then the system responds with status 200
    And the response includes device health metrics grouped by floor and tower

  Scenario: Resident is denied access to B2B dashboard
    Given an authenticated user with role RESIDENT
    When the resident requests the building dashboard overview
    Then the system responds with status 403 Forbidden

  Scenario: Valid CSV batch registers multiple QuakExit Hubs
    Given an authenticated B2B_SUPERVISOR with a valid CSV containing 10 device MAC addresses
    When the supervisor uploads the CSV batch file
    Then the system responds with status 201 and registers all 10 devices

  Scenario: Corrupted CSV file is rejected
    Given an authenticated B2B_SUPERVISOR with a CSV containing malformed rows
    When the supervisor uploads the CSV batch file
    Then the system responds with status 400 and reports the invalid rows
