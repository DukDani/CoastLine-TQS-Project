@CL-41
Feature: Compare and buy a pass
  As a tourist
  I want to compare and buy a single trip, day pass or multi-day pass with my card
  So that I can ride straight away

  # Rules: BR8 every date belongs to exactly one season (low, mid, high, event) and prices follow it; BR6 a pass runs
  # from its first unlock until 23:59 on its last day in the town (a day pass the same day, a 3-day pass two days
  # later, a 7-day pass six days later), not for whole periods of 24 h. A single trip covers one unlock.
  # Payments go through the sandbox, which knows Stripe's test cards: "pm_card_visa" is approved and
  # "pm_card_chargeDeclined" is declined. Unlocking needs something bought (US2.1).
  # Out of scope here: the deposit hold and overtime (US2.2), the tourist dashboard (US3.4).

  @BR8 @TEST_CL-152
  Scenario Outline: Prices follow today's season
    Given today is in <season> season
    When a visitor compares the passes
    Then the offers follow <season> season
    And a single trip costs <single> and a day pass costs <day>

    Examples:
      | season | single | day   |
      | LOW    | 1.50   | 6.00  |
      | MID    | 2.00   | 7.50  |
      | HIGH   | 2.50   | 9.00  |
      | EVENT  | 3.00   | 11.00 |

  @BR8 @TEST_CL-153
  Scenario: A pass is charged at today's season price
    Given today is in HIGH season
    When tourist "lena.passe@example.com" buys a DAY pass with card "pm_card_visa"
    Then the purchase is accepted
    And tourist "lena.passe@example.com" holds 1 pass
    And the DAY pass of "lena.passe@example.com" cost 9.00 in HIGH season and has not started

  @TEST_CL-154
  Scenario: A failed sandbox payment leaves no active pass
    Given vehicle "PS-001" is AVAILABLE with battery 80 %
    When tourist "lena.passe@example.com" buys a DAY pass with card "pm_card_chargeDeclined"
    Then the purchase is refused because the payment was declined
    And tourist "lena.passe@example.com" holds 0 passes
    When tourist "lena.passe@example.com" unlocks vehicle "PS-001" with what they bought
    Then the unlock is refused because a pass is needed
    And vehicle "PS-001" should be in state AVAILABLE

  @TEST_CL-155
  Scenario: Without a pass or a single trip a vehicle cannot be unlocked
    Given vehicle "PS-001" is AVAILABLE with battery 80 %
    When tourist "rui.passe@example.com" unlocks vehicle "PS-001" with what they bought
    Then the unlock is refused because a pass is needed
    And vehicle "PS-001" should be in state AVAILABLE

  @BR6 @TEST_CL-156
  Scenario Outline: A pass runs from its first unlock until 23:59 on its last day
    Given tourist "lena.passe@example.com" has bought a <product> pass
    And vehicle "PS-001" is AVAILABLE with battery 80 %
    When tourist "lena.passe@example.com" unlocks vehicle "PS-001" with what they bought
    Then the unlock is accepted
    And the <product> pass of "lena.passe@example.com" is valid until 23:59 on the day <days> days after its first unlock

    Examples:
      | product   | days |
      | DAY       | 0    |
      | THREE_DAY | 2    |
      | SEVEN_DAY | 6    |

  @BR6 @TEST_CL-157
  Scenario: A single trip is used up by its unlock
    Given tourist "lena.passe@example.com" has bought a SINGLE_TRIP pass
    And vehicle "PS-001" is AVAILABLE with battery 80 %
    When tourist "lena.passe@example.com" unlocks vehicle "PS-001" with what they bought
    Then the unlock is accepted
    And the SINGLE_TRIP pass of "lena.passe@example.com" is USED

  @BR6 @TEST_CL-158
  Scenario Outline: A day pass from an earlier day or a used single trip does not cover a new unlock
    Given tourist "lena.passe@example.com" has a <product> pass first unlocked yesterday
    And vehicle "PS-001" is AVAILABLE with battery 80 %
    When tourist "lena.passe@example.com" unlocks vehicle "PS-001" with what they bought
    Then the unlock is refused because a pass is needed

    Examples:
      | product     |
      | DAY         |
      | SINGLE_TRIP |
