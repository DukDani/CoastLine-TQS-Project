@CL-50 @BR13
Feature: Change a vehicle's state
  As an operator
  I want to change a vehicle's state (activate, deactivate, maintenance, retire)
  So that only usable vehicles are offered

  # Operator transitions, Product Specification 3.3. "retired" is final.
  # Reserve, unlock and end trip (available to reserved or in use, reserved to in use, in use to available)
  # belong to booking and trips (US3.2, US3.3): operators cannot request them.

  @TEST_CL-66
  Scenario Outline: A valid transition is accepted
    Given vehicle "LC-001" is in state <from>
    When the operator changes vehicle "LC-001" to state <to>
    Then the change is accepted
    And vehicle "LC-001" should be in state <to>

    Examples:
      | from        | to          |
      | AVAILABLE   | MAINTENANCE |
      | AVAILABLE   | INACTIVE    |
      | RESERVED    | AVAILABLE   |
      | IN_USE      | MAINTENANCE |
      | MAINTENANCE | AVAILABLE   |
      | MAINTENANCE | RETIRED     |
      | INACTIVE    | AVAILABLE   |
      | INACTIVE    | RETIRED     |

  @TEST_CL-64
  Scenario Outline: Any other transition is refused and the vehicle keeps its state
    Given vehicle "LC-001" is in state <from>
    When the operator changes vehicle "LC-001" to state <to>
    Then the change is refused because the transition is not allowed
    And vehicle "LC-001" should be in state <from>

    Examples:
      | from        | to          |
      | AVAILABLE   | RESERVED    |
      | AVAILABLE   | IN_USE      |
      | RESERVED    | IN_USE      |
      | IN_USE      | AVAILABLE   |
      | IN_USE      | RETIRED     |
      | IN_USE      | INACTIVE    |
      | AVAILABLE   | RETIRED     |
      | AVAILABLE   | AVAILABLE   |
      | RESERVED    | MAINTENANCE |
      | MAINTENANCE | INACTIVE    |
      | INACTIVE    | MAINTENANCE |
      | RETIRED     | AVAILABLE   |
      | RETIRED     | MAINTENANCE |

  @TEST_CL-65
  Scenario: An unknown vehicle cannot be changed
    When the operator changes vehicle "LC-404" to state INACTIVE
    Then the change is refused because the vehicle does not exist
