@CL-50 @BR13
Feature: Change a vehicle's state
  As an operator
  I want to change a vehicle's state (activate, deactivate, maintenance, retire)
  So that only usable vehicles are offered

  # Valid transitions, Product Specification 3.3. "retired" is final.

  Scenario Outline: A valid transition is accepted
    Given vehicle "LC-001" is in state <from>
    When the operator changes vehicle "LC-001" to state <to>
    Then the change is accepted
    And vehicle "LC-001" should be in state <to>

    Examples:
      | from        | to          |
      | AVAILABLE   | RESERVED    |
      | AVAILABLE   | IN_USE      |
      | AVAILABLE   | MAINTENANCE |
      | AVAILABLE   | INACTIVE    |
      | RESERVED    | IN_USE      |
      | RESERVED    | AVAILABLE   |
      | IN_USE      | AVAILABLE   |
      | IN_USE      | MAINTENANCE |
      | MAINTENANCE | AVAILABLE   |
      | MAINTENANCE | RETIRED     |
      | INACTIVE    | AVAILABLE   |
      | INACTIVE    | RETIRED     |

  Scenario Outline: Any other transition is refused and the vehicle keeps its state
    Given vehicle "LC-001" is in state <from>
    When the operator changes vehicle "LC-001" to state <to>
    Then the change is refused because the transition is not allowed
    And vehicle "LC-001" should be in state <from>

    Examples:
      | from        | to          |
      | IN_USE      | RETIRED     |
      | IN_USE      | INACTIVE    |
      | AVAILABLE   | RETIRED     |
      | AVAILABLE   | AVAILABLE   |
      | RESERVED    | MAINTENANCE |
      | MAINTENANCE | INACTIVE    |
      | INACTIVE    | MAINTENANCE |
      | RETIRED     | AVAILABLE   |
      | RETIRED     | MAINTENANCE |

  Scenario: An unknown vehicle cannot be changed
    When the operator changes vehicle "LC-404" to state INACTIVE
    Then the change is refused because the vehicle does not exist
