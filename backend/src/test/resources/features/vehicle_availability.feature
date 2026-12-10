@CL-43
Feature: See available vehicles per hub and type
  As a tourist
  I want to see the available vehicles per hub and type
  So that I know where to go

  Background:
    #@PRECOND_CL-63
    Given hub "HUB-TESTE" has these vehicles
      | code   | type      | status      | battery |
      | AV-001 | E_BIKE    | AVAILABLE   | 80      |
      | AV-002 | E_SCOOTER | AVAILABLE   | 60      |
      | AV-003 | E_BIKE    | IN_USE      | 90      |
      | AV-004 | E_BIKE    | MAINTENANCE | 90      |
      | AV-005 | E_BIKE    | RESERVED    | 90      |

  @TEST_CL-61
  Scenario: The tourist sees only the vehicles that can be booked at a hub
    When the tourist looks for available vehicles at hub "HUB-TESTE"
    Then the tourist sees the vehicles "AV-001, AV-002"

  @TEST_CL-60
  Scenario: The tourist narrows the list by vehicle type
    When the tourist looks for available "E_BIKE" vehicles at hub "HUB-TESTE"
    Then the tourist sees the vehicles "AV-001"

  @BR2 @TEST_CL-177
  Scenario: A vehicle with a reported fault is not included in the public catalogue
    Given vehicle "AV-FAULT" at hub "HUB-TESTE" reports fault "brake sensor fault"
    When the tourist looks for available vehicles at hub "HUB-TESTE"
    Then vehicle "AV-FAULT" is not offered

  @TEST_CL-59
  Scenario: A hub without vehicles shows an empty list
    When the tourist looks for available vehicles at hub "HUB-VAZIO"
    Then the tourist sees no vehicles

  @BR2 @TEST_CL-62
  Scenario Outline: A vehicle below the minimum battery is not offered
    Given vehicle "AV-006" at hub "HUB-TESTE" is available with battery <battery>%
    When the tourist looks for available vehicles at hub "HUB-TESTE"
    Then vehicle "AV-006" is <outcome>

    Examples:
      | battery | outcome     |
      | 0       | not offered |
      | 14      | not offered |
      | 15      | offered     |
      | 100     | offered     |
