@CL-49
Feature: Fleet overview reflects telemetry
  As a service operator
  I want to see every vehicle with its live battery level and status
  So that I know which vehicles can be booked

  Background:
    #@PRECOND_CL-58
    Given the fleet has 10 registered vehicles

  @TEST_CL-57
  Scenario: Operator sees the whole fleet
    When the operator opens the fleet overview
    Then the overview lists 10 vehicles

  @BR2 @CL-53 @TEST_CL-56
  Scenario: A vehicle with low battery cannot be booked
    When vehicle "ES-003" reports a battery level of 8%
    And the operator opens the fleet overview
    Then vehicle "ES-003" is shown with battery 8% and status "MAINTENANCE"

  @BR2 @CL-53 @TEST_CL-55
  Scenario: A vehicle with enough battery stays available
    When vehicle "CB-002" reports a battery level of 55%
    And the operator opens the fleet overview
    Then vehicle "CB-002" is shown with battery 55% and status "AVAILABLE"
