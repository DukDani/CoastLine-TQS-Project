@CL-44
Feature: Unlock a vehicle now or book it for later
  As a tourist
  I want to unlock a vehicle now or book one for later
  So that it is ready when I need it

  # Rules: BR9 one active trip per tourist; BR10 no overlapping bookings for the same vehicle (back-to-back slots
  # are allowed, and when two requests race exactly one succeeds); BR11 an unstarted booking expires 15 minutes
  # after its start time; BR2 a vehicle below the minimum battery (15 %) cannot be booked or unlocked.
  # Times are minutes from "now" (fixed at the start of each scenario).
  # Out of scope here: ending the trip (US3.3, CL-45), cancelling a booking, passes and deposits (US2.x).

  @BR9 @TEST_CL-129
  Scenario: Unlocking an available vehicle starts a trip
    Given vehicle "UB-001" is AVAILABLE with battery 80 %
    When tourist "ana.viagem@example.com" unlocks vehicle "UB-001"
    Then the response is accepted
    And vehicle "UB-001" should be in state IN_USE
    And tourist "ana.viagem@example.com" has an active trip

  @TEST_CL-120
  Scenario: An unknown vehicle cannot be unlocked
    When tourist "ana.viagem@example.com" unlocks vehicle "UB-404"
    Then the response is unknown

  @BR2 @TEST_CL-130
  Scenario Outline: A vehicle below the minimum battery cannot be unlocked
    Given vehicle "UB-001" is AVAILABLE with battery <battery> %
    When tourist "ana.viagem@example.com" unlocks vehicle "UB-001"
    Then the response is <result>

    Examples:
      | battery | result   |
      | 14      | refused  |
      | 15      | accepted |

  @TEST_CL-121
  Scenario Outline: Only an available vehicle can be unlocked now
    Given vehicle "UB-001" is <state> with battery 80 %
    When tourist "ana.viagem@example.com" unlocks vehicle "UB-001"
    Then the response is refused
    And vehicle "UB-001" should be in state <state>

    Examples:
      | state       |
      | RESERVED    |
      | IN_USE      |
      | MAINTENANCE |
      | INACTIVE    |
      | RETIRED     |

  @BR9 @TEST_CL-117
  Scenario: A tourist cannot unlock a second vehicle while a trip is active
    Given vehicle "UB-001" is AVAILABLE with battery 80 %
    And vehicle "UB-002" is AVAILABLE with battery 80 %
    And tourist "ana.viagem@example.com" has unlocked vehicle "UB-001"
    When tourist "ana.viagem@example.com" unlocks vehicle "UB-002"
    Then the response is refused
    And vehicle "UB-002" should be in state AVAILABLE

  @TEST_CL-118
  Scenario: Booking a vehicle for later reserves it
    Given vehicle "UB-001" is AVAILABLE with battery 80 %
    When tourist "ana.viagem@example.com" books vehicle "UB-001" from 60 to 120 minutes from now
    Then the response is accepted
    And vehicle "UB-001" should be in state RESERVED
    And vehicle "UB-001" has 1 booking

  @BR2 @TEST_CL-124
  Scenario Outline: A vehicle below the minimum battery cannot be booked
    Given vehicle "UB-001" is AVAILABLE with battery <battery> %
    When tourist "ana.viagem@example.com" books vehicle "UB-001" from 60 to 120 minutes from now
    Then the response is <result>

    Examples:
      | battery | result   |
      | 14      | refused  |
      | 15      | accepted |

  @TEST_CL-125
  Scenario Outline: A booking must start in the future and end after it starts
    Given vehicle "UB-001" is AVAILABLE with battery 80 %
    When tourist "ana.viagem@example.com" books vehicle "UB-001" from <from> to <to> minutes from now
    Then the response is invalid
    And vehicle "UB-001" has 0 bookings

    Examples:
      | from | to |
      | -10  | 30 |
      | 60   | 30 |
      | 60   | 60 |

  @BR10 @TEST_CL-119
  Scenario Outline: Bookings for the same vehicle cannot overlap, but back-to-back slots are allowed
    Given vehicle "UB-001" is AVAILABLE with battery 80 %
    And tourist "ana.viagem@example.com" has booked vehicle "UB-001" from 60 to 120 minutes from now
    When tourist "rui.viagem@example.com" books vehicle "UB-001" from <from> to <to> minutes from now
    Then the response is <result>

    Examples:
      | from | to  | result   |
      | 90   | 150 | refused  |
      | 30   | 90  | refused  |
      | 70   | 100 | refused  |
      | 30   | 150 | refused  |
      | 60   | 120 | refused  |
      | 10   | 60  | accepted |
      | 120  | 180 | accepted |

  @BR10 @TEST_CL-131
  Scenario: When two tourists book the same slot at the same time exactly one succeeds
    Given vehicle "UB-001" is AVAILABLE with battery 80 %
    When tourists "ana.viagem@example.com" and "rui.viagem@example.com" both book vehicle "UB-001" from 60 to 120 minutes from now at the same time
    Then exactly one of the two responses is accepted
    And vehicle "UB-001" has 1 booking

  @BR11 @TEST_CL-128
  Scenario Outline: An unstarted booking expires 15 minutes after its start time
    Given vehicle "UB-001" is RESERVED with battery 80 %
    And tourist "ana.viagem@example.com" has a booking for vehicle "UB-001" that started <minutes> minutes ago
    When the expiry job runs
    Then the booking for vehicle "UB-001" is <booking>
    And vehicle "UB-001" should be in state <state>

    Examples:
      | minutes | booking | state     |
      | 14      | BOOKED  | RESERVED  |
      | 16      | EXPIRED | AVAILABLE |

  @BR11 @TEST_CL-122
  Scenario Outline: A booking can be unlocked by its tourist from its start time until it expires
    Given vehicle "UB-001" is RESERVED with battery 80 %
    And tourist "ana.viagem@example.com" has a booking for vehicle "UB-001" that started <minutes> minutes ago
    When tourist "ana.viagem@example.com" unlocks the booking for vehicle "UB-001"
    Then the response is <result>
    And vehicle "UB-001" should be in state <state>

    Examples:
      | minutes | result   | state    |
      | 10      | accepted | IN_USE   |
      | 16      | refused  | RESERVED |

  @BR11 @TEST_CL-132
  Scenario: A booking cannot be unlocked before it starts
    Given vehicle "UB-001" is AVAILABLE with battery 80 %
    And tourist "ana.viagem@example.com" has booked vehicle "UB-001" from 30 to 90 minutes from now
    When tourist "ana.viagem@example.com" unlocks the booking for vehicle "UB-001"
    Then the response is refused
    And vehicle "UB-001" should be in state RESERVED

  @TEST_CL-123
  Scenario: Only the tourist who booked can unlock the booking
    Given vehicle "UB-001" is RESERVED with battery 80 %
    And tourist "ana.viagem@example.com" has a booking for vehicle "UB-001" that started 5 minutes ago
    When tourist "rui.viagem@example.com" unlocks the booking for vehicle "UB-001"
    Then the response is forbidden
    And vehicle "UB-001" should be in state RESERVED

  @BR9 @TEST_CL-126
  Scenario: A tourist with an active trip cannot unlock a booking
    Given vehicle "UB-001" is AVAILABLE with battery 80 %
    And vehicle "UB-002" is RESERVED with battery 80 %
    And tourist "ana.viagem@example.com" has unlocked vehicle "UB-001"
    And tourist "ana.viagem@example.com" has a booking for vehicle "UB-002" that started 5 minutes ago
    When tourist "ana.viagem@example.com" unlocks the booking for vehicle "UB-002"
    Then the response is refused
    And vehicle "UB-002" should be in state RESERVED

  # Telemetry only moves an AVAILABLE vehicle to maintenance, so a reserved one can fall below the minimum.
  @BR2 @TEST_CL-127
  Scenario Outline: A reserved vehicle below the minimum battery cannot be unlocked through its booking
    Given vehicle "UB-001" is RESERVED with battery <battery> %
    And tourist "ana.viagem@example.com" has a booking for vehicle "UB-001" that started 5 minutes ago
    When tourist "ana.viagem@example.com" unlocks the booking for vehicle "UB-001"
    Then the response is <result>
    And vehicle "UB-001" should be in state <state>

    Examples:
      | battery | result   | state    |
      | 14      | refused  | RESERVED |
      | 15      | accepted | IN_USE   |
