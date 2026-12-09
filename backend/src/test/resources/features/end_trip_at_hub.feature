@CL-45
Feature: End a trip at a hub
  As a tourist
  I want to end my trip at a hub
  So that I stop being charged

  # Rules: BR4 a trip ends only at a hub: the vehicle must be within 30 m of one; BR3 a trip cannot end at a hub that
  # is at its capacity, and the nearest hub with space is suggested.
  # Test hubs sit far from the town's real ones: E1 holds 2 vehicles, E2 (110 m north of E1) and E3 (1100 m north)
  # hold 5. The vehicle's position is the last telemetry position, so the tourist sends nothing.
  # These hubs are in no zone, so only their own capacity counts; zone caps per season are in
  # season_calendar_and_zone_caps.feature (US4.1, CL-47).
  # Charging when the trip ends is US2.2.

  Background:
    Given a hub "HUB-E1" at latitude 10.0 and longitude 10.0 with capacity 2
    And a hub "HUB-E2" 110 metres north of hub "HUB-E1" with capacity 5
    And a hub "HUB-E3" 1100 metres north of hub "HUB-E1" with capacity 5

  @BR4 @TEST_CL-145
  Scenario: Ending within 30 metres of a hub parks the vehicle there
    Given tourist "ana.fim@example.com" is riding vehicle "ET-001" which is 29 metres north of hub "HUB-E1"
    When tourist "ana.fim@example.com" ends the trip of vehicle "ET-001"
    Then the trip end is accepted
    And vehicle "ET-001" should be in state AVAILABLE
    And vehicle "ET-001" is locked at hub "HUB-E1"
    And tourist "ana.fim@example.com" has no active trip

  @BR4 @TEST_CL-146
  Scenario Outline: Ending more than 30 metres from every hub is refused
    Given tourist "ana.fim@example.com" is riding vehicle "ET-001" which is <distance> metres north of hub "HUB-E1"
    When tourist "ana.fim@example.com" ends the trip of vehicle "ET-001"
    Then the trip end is refused
    And vehicle "ET-001" should be in state IN_USE
    And tourist "ana.fim@example.com" has an active trip

    Examples:
      | distance |
      | 31       |
      | 55       |

  @BR4 @TEST_CL-147
  Scenario: Ending when the vehicle's position is unknown is refused
    Given tourist "ana.fim@example.com" is riding vehicle "ET-001" which has no known position
    When tourist "ana.fim@example.com" ends the trip of vehicle "ET-001"
    Then the trip end is refused
    And vehicle "ET-001" should be in state IN_USE
    And tourist "ana.fim@example.com" has an active trip

  @BR3 @TEST_CL-148
  Scenario Outline: The last free space of a hub is accepted, a full hub refuses
    Given hub "HUB-E1" already holds <held> vehicles
    And tourist "ana.fim@example.com" is riding vehicle "ET-001" which is 10 metres north of hub "HUB-E1"
    When tourist "ana.fim@example.com" ends the trip of vehicle "ET-001"
    Then the trip end is <result>
    And vehicle "ET-001" should be in state <state>

    Examples:
      | held | result   | state     |
      | 1    | accepted | AVAILABLE |
      | 2    | refused  | IN_USE    |

  @BR3 @TEST_CL-149
  Scenario: A full hub suggests the nearest hub with space
    Given hub "HUB-E1" already holds 2 vehicles
    And tourist "ana.fim@example.com" is riding vehicle "ET-001" which is 10 metres north of hub "HUB-E1"
    When tourist "ana.fim@example.com" ends the trip of vehicle "ET-001"
    Then the trip end is refused
    And the refusal suggests hub "HUB-E2"
    And tourist "ana.fim@example.com" has an active trip

  @BR3 @TEST_CL-150
  Scenario: The suggestion skips hubs that are full too
    Given hub "HUB-E1" already holds 2 vehicles
    And hub "HUB-E2" already holds 5 vehicles
    And tourist "ana.fim@example.com" is riding vehicle "ET-001" which is 10 metres north of hub "HUB-E1"
    When tourist "ana.fim@example.com" ends the trip of vehicle "ET-001"
    Then the trip end is refused
    And the refusal suggests hub "HUB-E3"

  @BR3 @TEST_CL-151
  Scenario: When two tourists end at the last free space at the same time exactly one succeeds
    Given hub "HUB-E1" already holds 1 vehicle
    And tourist "ana.fim@example.com" is riding vehicle "ET-001" which is 10 metres north of hub "HUB-E1"
    And tourist "rui.fim@example.com" is riding vehicle "ET-002" which is 10 metres north of hub "HUB-E1"
    When tourists "ana.fim@example.com" and "rui.fim@example.com" both end their trips at the same time
    Then exactly one of the two trip ends is accepted
