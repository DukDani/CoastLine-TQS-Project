@CL-49
Feature: Register hubs and vehicles, fleet status per hub
  As an operator
  I want to register hubs and vehicles and see fleet status per hub
  So that I manage the fleet at a glance

  # Not covered yet, they depend on other stories:
  # - open tickets in the fleet status (maintenance tickets, US6.1)
  # - only operators can register, other roles get 403 (roles, US1.2)

  Scenario: An operator registers a hub
    When the operator registers hub "HUB-NOVO" named "Hub Novo" at position 40.64, -8.65 with capacity 20
    Then the registration is accepted
    And hub "HUB-NOVO" is stored with capacity 20

  Scenario: A duplicate hub code is refused
    When the operator registers hub "HUB-CENTRO" named "Outro Centro" at position 40.64, -8.65 with capacity 20
    Then the registration is refused because the code already exists

  Scenario: An operator registers a vehicle at a hub
    Given hub "HUB-NOVO" is registered
    When the operator registers vehicle "RG-001" of type "E_BIKE" at hub "HUB-NOVO"
    Then the registration is accepted
    And vehicle "RG-001" is registered with state AVAILABLE

  Scenario: A duplicate vehicle code is refused
    When the operator registers vehicle "EB-001" of type "E_BIKE" at hub "HUB-CENTRO"
    Then the registration is refused because the code already exists

  Scenario: A vehicle cannot be registered at an unknown hub
    When the operator registers vehicle "RG-002" of type "E_BIKE" at hub "HUB-NAO-EXISTE"
    Then the registration is refused because the hub does not exist
    And vehicle "RG-002" is not stored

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
