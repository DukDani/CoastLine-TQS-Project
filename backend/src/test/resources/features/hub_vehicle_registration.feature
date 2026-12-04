@CL-49
Feature: Register hubs and vehicles, fleet status per hub
  As an operator
  I want to register hubs and vehicles and see fleet status per hub
  So that I manage the fleet at a glance

  # Not covered yet, it depends on another story:
  # - open tickets in the fleet status (maintenance tickets, US6.1)

  @TEST_CL-97
  Scenario: An operator registers a hub
    When the operator registers hub "HUB-NOVO" named "Hub Novo" at position 40.64, -8.65 with capacity 20
    Then the registration is accepted
    And hub "HUB-NOVO" is stored with capacity 20

  @TEST_CL-99
  Scenario: A duplicate hub code is refused
    When the operator registers hub "HUB-CENTRO" named "Outro Centro" at position 40.64, -8.65 with capacity 20
    Then the registration is refused because the code already exists

  @TEST_CL-104
  Scenario: An operator registers a vehicle at a hub
    Given hub "HUB-NOVO" is registered
    When the operator registers vehicle "RG-001" of type "E_BIKE" at hub "HUB-NOVO"
    Then the registration is accepted
    And vehicle "RG-001" is registered with state AVAILABLE

  @TEST_CL-100
  Scenario: A duplicate vehicle code is refused
    When the operator registers vehicle "EB-001" of type "E_BIKE" at hub "HUB-CENTRO"
    Then the registration is refused because the code already exists

  @TEST_CL-98
  Scenario: A vehicle cannot be registered at an unknown hub
    When the operator registers vehicle "RG-002" of type "E_BIKE" at hub "HUB-NAO-EXISTE"
    Then the registration is refused because the hub does not exist
    And vehicle "RG-002" is not stored

  @TEST_CL-96
  Scenario: An admin can also register a hub
    When a "ADMIN" registers hub "HUB-ADMIN" named "Hub Admin" at position 40.64, -8.65 with capacity 10
    Then the registration is accepted
    And hub "HUB-ADMIN" is stored with capacity 10

  @TEST_CL-101
  Scenario: Someone who is not logged in cannot register a hub
    When someone who is not logged in registers hub "HUB-ANON" named "Hub Anon" at position 40.64, -8.65 with capacity 10
    Then the registration needs authentication
    And hub "HUB-ANON" is not stored

  @TEST_CL-102
  Scenario Outline: Only operators and admins register vehicles
    When a "<role>" registers vehicle "RG-003" of type "E_BIKE" at hub "HUB-CENTRO"
    Then the registration is forbidden
    And vehicle "RG-003" is not stored

    Examples:
      | role                 |
      | TOURIST              |
      | TECHNICIAN           |
      | MUNICIPALITY_MANAGER |

  @TEST_CL-103
  Scenario: The fleet status shows the vehicles of each hub per state
    Given hub "HUB-STATUS" is registered
    And hub "HUB-STATUS" has these vehicles
      | code   | type      | status      | battery |
      | FS-001 | E_BIKE    | AVAILABLE   | 80      |
      | FS-002 | E_SCOOTER | AVAILABLE   | 60      |
      | FS-003 | E_BIKE    | MAINTENANCE | 90      |
    When the operator opens the fleet status
    Then the fleet status of hub "HUB-STATUS" is
      | state       | vehicles |
      | AVAILABLE   | 2        |
      | MAINTENANCE | 1        |
      | IN_USE      | 0        |
      | RESERVED    | 0        |
      | RETIRED     | 0        |
      | INACTIVE    | 0        |
