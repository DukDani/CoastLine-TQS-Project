@CL-51 @US6.1
Feature: Open and assign maintenance tickets with seasonal SLA
  As an operator
  I want to open a maintenance ticket and assign it to a technician
  So that repairs meet the seasonal contract deadline

  @BR14 @TEST_CL-164
  Scenario: Opening a ticket in high season assigns a four-hour SLA
    Given the maintenance clock is set to "2026-07-01T10:00:00Z"
    And maintenance vehicle "CL51-001" is "AVAILABLE" and technician "cl51.tech@example.com" exists
    When the operator opens a maintenance ticket for "CL51-001" assigned to "cl51.tech@example.com"
    Then the maintenance ticket is created with a 4 hour SLA and a matching deadline
    And maintenance vehicle "CL51-001" is in state "MAINTENANCE"

  @BR14 @TEST_CL-165
  Scenario: Opening a ticket outside high season assigns a twenty-four-hour SLA
    Given the maintenance clock is set to "2026-12-01T10:00:00Z"
    And maintenance vehicle "CL51-003" is "AVAILABLE" and technician "cl51.tech@example.com" exists
    When the operator opens a maintenance ticket for "CL51-003" assigned to "cl51.tech@example.com"
    Then the maintenance ticket is created with a 24 hour SLA and a matching deadline
    And maintenance vehicle "CL51-003" is in state "MAINTENANCE"

  @TEST_CL-166
  Scenario: A vehicle in use is not interrupted for maintenance
    Given maintenance vehicle "CL51-002" is "IN_USE" and technician "cl51.tech@example.com" exists
    When the operator opens a maintenance ticket for "CL51-002" assigned to "cl51.tech@example.com"
    Then the maintenance ticket request is refused with status 409
    And maintenance vehicle "CL51-002" is in state "IN_USE"
