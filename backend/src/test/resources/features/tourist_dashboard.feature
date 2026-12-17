@CL-46
Feature: Tourist dashboard
  As a tourist
  I want a dashboard with my active and past trips, passes and charges
  So that I can track what I spend

  # Rules: BR5 a trip may last 120 minutes; a trip that runs more than 5 minutes past that (the grace period) is
  # charged EUR 0.20 for every minute beyond the 120, a started minute counting as a whole one. BR7 a EUR 20 deposit
  # is held from a pass's first unlock and released when the pass ends. The deposit is not money spent, so it is
  # not in the total. A tourist sees only their own data.
  # Out of scope here: charging the overtime and holding the deposit, covered by deposit_and_overtime.feature (US2.2),
  # and changing the maximum duration (US4.2). These scenarios set up trips and passes directly, with nothing stored
  # as charged or held, so the dashboard shows what these rules give, as it does for data from before US2.2.

  @TEST_CL-172
  Scenario: The dashboard shows the active trip and the past trips with their duration and cost
    Given tourist "eva.painel@example.com" rode vehicle "DB-001" for 30 minutes yesterday
    And tourist "eva.painel@example.com" has been riding vehicle "DB-002" for 10 minutes
    When tourist "eva.painel@example.com" opens the dashboard
    Then the active trip is on vehicle "DB-002"
    And the dashboard lists 1 past trip
    And the past trip on vehicle "DB-001" lasted 30 minutes and cost 0.00

  @BR5 @TEST_CL-173
  Scenario Outline: Overtime is charged only beyond the maximum duration and its grace period
    Given tourist "eva.painel@example.com" rode vehicle "DB-001" for <minutes> minutes yesterday
    When tourist "eva.painel@example.com" opens the dashboard
    Then the past trip on vehicle "DB-001" lasted <minutes> minutes and cost <cost>
    And the dashboard total charged is <cost>

    Examples:
      | minutes | cost |
      | 120     | 0.00 |
      | 125     | 0.00 |
      | 126     | 1.20 |
      | 150     | 6.00 |

  @BR7 @TEST_CL-174
  Scenario: The current pass, its deposit hold and every charge are listed
    Given tourist "eva.painel@example.com" bought a DAY pass for 9.00 and first unlocked it today
    And tourist "eva.painel@example.com" rode vehicle "DB-001" for 130 minutes today
    When tourist "eva.painel@example.com" opens the dashboard
    Then the current pass is a DAY pass valid until 23:59 today
    And the dashboard lists a PASS charge of 9.00 that is CHARGED
    And the dashboard lists a DEPOSIT_HOLD charge of 20.00 that is HELD
    And the dashboard lists an OVERTIME charge of 2.00 that is CHARGED
    And the dashboard total charged is 11.00

  @BR7 @TEST_CL-175
  Scenario: The deposit is released once the pass has ended
    Given tourist "eva.painel@example.com" bought a DAY pass for 9.00 and first unlocked it yesterday
    When tourist "eva.painel@example.com" opens the dashboard
    Then the dashboard has no current pass
    And the dashboard lists a DEPOSIT_HOLD charge of 20.00 that is RELEASED
    And the dashboard total charged is 9.00

  @TEST_CL-176
  Scenario: A tourist sees only their own trips and charges
    Given tourist "eva.painel@example.com" rode vehicle "DB-001" for 30 minutes yesterday
    And tourist "eva.painel@example.com" bought a DAY pass for 9.00 and first unlocked it yesterday
    When tourist "rui.painel@example.com" opens the dashboard
    Then the dashboard lists 0 past trips
    And the dashboard total charged is 0.00
    When tourist "rui.painel@example.com" asks for the trip on vehicle "DB-001" of "eva.painel@example.com"
    Then the request for the trip is forbidden
