@CL-48
Feature: Zone speed limits and maximum trip duration
  As the municipality manager
  I want to set speed limits per zone and the maximum trip duration
  So that the service follows town rules

  # Rules: BR12 every zone has a speed limit; a zone without its own limit follows the limit for other roads.
  # Limits are whole km/h from 5 to 25 (25 km/h is the legal top speed of shared e-bikes and e-scooters).
  # BR5 a trip may last the maximum duration (120 minutes unless the manager changes it, from 30 to 480); a trip
  # that runs more than 5 minutes past it is charged EUR 0.20 for every minute beyond the maximum.
  # A trip keeps the maximum in force when it ended, so a later change never alters a charge already made.
  # Seed data: the old town is limited to 10 km/h and the beach (the promenade) to 15 km/h; other roads to 25 km/h.
  # Anyone can read the rules, so tourists know them before riding; only the municipality manager or an admin
  # changes them. Out of scope here: the vehicles slowing down on their own (the fleet firmware).

  @BR12 @TEST_CL-182
  Scenario: The town's speed limits follow scenario S4
    When a visitor reads the town rules
    Then zone "OLD-TOWN" is limited to 10 km/h
    And zone "BEACH" is limited to 15 km/h
    And other roads are limited to 25 km/h
    And the maximum trip duration is 120 minutes

  @BR12 @TEST_CL-183
  Scenario: The manager sets a zone's speed limit
    When the municipality manager limits zone "BEACH" to 20 km/h
    Then the change of rules is accepted
    And zone "BEACH" is limited to 20 km/h

  @BR12 @TEST_CL-184
  Scenario Outline: A speed limit outside 5 to 25 km/h is refused
    When the municipality manager limits zone "BEACH" to <limit> km/h
    Then the change of rules is refused as invalid
    And zone "BEACH" is limited to 15 km/h

    Examples:
      | limit |
      | 4     |
      | 26    |

  @BR12 @TEST_CL-185
  Scenario: A zone without its own limit follows the limit for other roads
    Given the municipality manager removes the own speed limit of zone "BEACH"
    When the municipality manager sets other roads to 20 km/h and the maximum trip duration to 120 minutes
    Then the change of rules is accepted
    And zone "BEACH" is limited to 20 km/h
    And zone "OLD-TOWN" is limited to 10 km/h

  @BR5 @TEST_CL-186
  Scenario: A shorter maximum trip duration makes overtime start earlier
    Given the municipality manager sets other roads to 25 km/h and the maximum trip duration to 90 minutes
    And tourist "eva.regras@example.com" rode vehicle "SL-001" for 100 minutes yesterday
    When tourist "eva.regras@example.com" opens the dashboard
    Then the past trip on vehicle "SL-001" lasted 100 minutes and cost 2.00

  @BR5 @TEST_CL-187
  Scenario: Changing the maximum does not change the overtime of trips that have ended
    Given tourist "eva.regras@example.com" rode vehicle "SL-001" for 100 minutes yesterday
    When the municipality manager sets other roads to 25 km/h and the maximum trip duration to 90 minutes
    And tourist "eva.regras@example.com" opens the dashboard
    Then the past trip on vehicle "SL-001" lasted 100 minutes and cost 0.00

  @BR5 @TEST_CL-188
  Scenario Outline: A maximum trip duration outside 30 to 480 minutes is refused
    When the municipality manager sets other roads to 25 km/h and the maximum trip duration to <minutes> minutes
    Then the change of rules is refused as invalid
    And the maximum trip duration is 120 minutes

    Examples:
      | minutes |
      | 29      |
      | 481     |

  @TEST_CL-189
  Scenario: Only the municipality manager or an admin changes the rules
    When tourist "eva.regras@example.com" tries to set the maximum trip duration to 60 minutes
    Then the change of rules is forbidden
    And the maximum trip duration is 120 minutes
