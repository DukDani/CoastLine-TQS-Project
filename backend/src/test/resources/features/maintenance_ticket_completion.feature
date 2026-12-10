@CL-52 @US6.2
Feature: Technicians work and close maintenance tickets
  As a technician
  I want my tickets ordered by SLA deadline and to close them when done
  So that I fix the most urgent first

  @TEST_CL-160
  Scenario: Technician sees only assigned tickets ordered by deadline
    Given maintenance tickets exist for two technicians with different deadlines
    When the technician requests their maintenance tickets
    Then only their assigned tickets are returned in deadline order

  @BR13 @BR14 @TEST_CL-161
  Scenario: Closing an overdue ticket records a breach and releases the vehicle
    Given the maintenance clock is set to "2026-07-01T15:00:00Z"
    And an overdue maintenance ticket is assigned to "cl52.tech@example.com" for vehicle "CL52-001"
    When the assigned technician closes the maintenance ticket
    Then the ticket is closed and the SLA breach is recorded
    And maintenance vehicle "CL52-001" is in state "AVAILABLE"
    And maintenance vehicle "CL52-001" has no fault

  @BR13 @TEST_CL-162
  Scenario: Closing a ticket does not release a vehicle with another open ticket
    Given the maintenance clock is set to "2026-07-01T12:00:00Z"
    And two open tickets are assigned to technicians for maintenance vehicle "CL52-002"
    When the assigned technician closes the maintenance ticket
    Then maintenance vehicle "CL52-002" remains in state "MAINTENANCE"

  @BR13 @TEST_CL-163
  Scenario: Closing a ticket does not restore a retired vehicle
    Given the maintenance clock is set to "2026-07-01T12:00:00Z"
    And an open maintenance ticket is assigned to "cl52.tech@example.com" for retired vehicle "CL52-003"
    When the assigned technician closes the maintenance ticket
    Then maintenance vehicle "CL52-003" remains in state "RETIRED"
