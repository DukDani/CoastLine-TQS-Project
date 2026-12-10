@CL-47
Feature: Season calendar and zone caps
  As the municipality manager
  I want to define the season calendar and the vehicle cap per zone for each season
  So that busy areas are not cluttered in summer

  # Rules: BR8 every date belongs to exactly one season: periods cannot overlap, both ends of a period are included,
  # and a date outside every period is LOW. BR3 a trip cannot end at a hub whose zone already holds its cap for
  # today's season (scenario S4: the beach zone takes 30 vehicles in low season and 60 in high season).
  # The manager works through the API. Calendar periods are set in 2031, clear of the seeded calendar. Test hubs sit far
  # from the town's real ones and hold 40 vehicles each, so only the zone cap can refuse; Z3 is outside the zone.

  Rule: Seasons cannot overlap; every date belongs to exactly one season

    Background:
      Given the season calendar has a HIGH period "Summer 2031" from 2031-06-15 to 2031-09-15

    @BR8 @TEST_CL-167
    Scenario Outline: A period that shares a day with another is refused
      When the municipality manager adds a <season> period "<name>" from <from> to <to>
      Then the period is <result>

      Examples:
        | season | name            | from       | to         | result  |
        | EVENT  | Festival 2031   | 2031-09-15 | 2031-09-17 | refused |
        | EVENT  | Mid-summer 2031 | 2031-08-10 | 2031-08-12 | refused |
        | MID    | Spring 2031     | 2031-04-01 | 2031-06-15 | refused |
        | MID    | Autumn 2031     | 2031-09-16 | 2031-10-31 | added   |

    @BR8 @TEST_CL-168
    Scenario Outline: Every date is in exactly one season, both ends of a period included
      Given the municipality manager adds a MID period "Spring 2031" from 2031-04-01 to 2031-06-14
      Then the date <date> is in <season> season

      Examples:
        | date       | season |
        | 2031-03-31 | LOW    |
        | 2031-04-01 | MID    |
        | 2031-06-14 | MID    |
        | 2031-06-15 | HIGH   |
        | 2031-09-15 | HIGH   |
        | 2031-09-16 | LOW    |

  Rule: Each zone has a vehicle cap per season, and a trip cannot end in a zone at today's cap

    Background:
      Given the municipality manager adds zone "BDD-BEACH" named "Test beach" with caps low 30, mid 40, high 60 and event 60
      And a hub "HUB-Z1" at latitude 20.0 and longitude 20.0 with capacity 40
      And a hub "HUB-Z2" 110 metres north of hub "HUB-Z1" with capacity 40
      And a hub "HUB-Z3" 1100 metres north of hub "HUB-Z1" with capacity 40
      And the municipality manager puts hubs "HUB-Z1" and "HUB-Z2" into zone "BDD-BEACH"

    @BR3 @TEST_CL-169
    Scenario Outline: The last place under the zone's cap for today's season is accepted, the next is refused
      Given today is in <season> season
      And hub "HUB-Z1" already holds <atZ1> vehicles
      And hub "HUB-Z2" already holds <atZ2> vehicles
      And tourist "ana.zona@example.com" is riding vehicle "ZC-001" which is 10 metres north of hub "HUB-Z1"
      When tourist "ana.zona@example.com" ends the trip of vehicle "ZC-001"
      Then the trip end is <result>

      Examples:
        | season | atZ1 | atZ2 | result   |
        | LOW    | 20   | 9    | accepted |
        | LOW    | 20   | 10   | refused  |
        | HIGH   | 30   | 29   | accepted |
        | HIGH   | 30   | 30   | refused  |

    @BR3 @TEST_CL-170
    Scenario: A zone at its cap names the zone and suggests the nearest hub outside it
      Given today is in HIGH season
      And hub "HUB-Z1" already holds 30 vehicles
      And hub "HUB-Z2" already holds 30 vehicles
      And tourist "ana.zona@example.com" is riding vehicle "ZC-001" which is 10 metres north of hub "HUB-Z1"
      When tourist "ana.zona@example.com" ends the trip of vehicle "ZC-001"
      Then the trip end is refused
      And the refusal names the zone "Test beach"
      And the refusal suggests hub "HUB-Z3"
      And tourist "ana.zona@example.com" has an active trip

    @BR3 @TEST_CL-171
    Scenario: Raising the cap of today's season lets the trip end
      Given today is in LOW season
      And hub "HUB-Z1" already holds 30 vehicles
      And tourist "ana.zona@example.com" is riding vehicle "ZC-001" which is 10 metres north of hub "HUB-Z1"
      When the municipality manager changes the caps of zone "BDD-BEACH" to low 31, mid 40, high 60 and event 60
      And tourist "ana.zona@example.com" ends the trip of vehicle "ZC-001"
      Then the trip end is accepted
