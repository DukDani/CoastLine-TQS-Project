@CL-42 @US2.2
Feature: Deposit hold and overtime charges
  As a tourist
  I want a deposit held while my pass is active and overtime charged only beyond the allowed time
  So that charges are fair and predictable

  # Rules: BR7 a EUR 20 deposit is held on the card a pass was bought with, at the pass's first unlock, and released
  # when the pass ends if nothing is unpaid; unpaid overtime is taken from the deposit first and the rest released.
  # A pass ends when its validity does; a single trip ends with the trip it paid for. BR5 a trip may last 120 minutes,
  # or until its booking ends if that comes first; a trip that runs more than 5 minutes past that (the grace period)
  # is charged EUR 0.20 for every minute beyond it, a started minute counting as a whole one. The overtime is charged
  # when the trip ends; a declined card does not stop the trip from ending, the charge stays unpaid.
  # Payments go through the payment sandbox: pm_card_visa is approved, pm_card_chargeDeclined is declined.

  Background:
    Given a hub "HUB-OT" at latitude 30.0 and longitude 30.0 with capacity 10

  @BR7 @TEST_CL-190
  Scenario: The first unlock of a pass holds a EUR 20 deposit on its card
    Given tourist "ines.caucao@example.com" has bought a DAY pass with card "pm_card_visa"
    And vehicle "OT-001" is AVAILABLE with battery 80 %
    When tourist "ines.caucao@example.com" unlocks vehicle "OT-001" with what they bought
    Then the unlock is accepted
    And a deposit of 20.00 is HELD for tourist "ines.caucao@example.com"

  @BR7 @TEST_CL-191
  Scenario: Later unlocks with the same pass hold no second deposit
    Given tourist "ines.caucao@example.com" has bought a DAY pass with card "pm_card_visa"
    And tourist "ines.caucao@example.com" unlocked vehicle "OT-001" with what they bought and ended the trip at hub "HUB-OT"
    And vehicle "OT-002" is AVAILABLE with battery 80 %
    When tourist "ines.caucao@example.com" unlocks vehicle "OT-002" with what they bought
    Then the unlock is accepted
    And tourist "ines.caucao@example.com" has 1 deposit

  @BR7 @TEST_CL-192
  Scenario: A pass that is still running keeps its deposit
    Given tourist "ines.caucao@example.com" has a DAY pass first unlocked today with its deposit held
    When the deposits are settled
    Then a deposit of 20.00 is HELD for tourist "ines.caucao@example.com"

  @BR7 @TEST_CL-193
  Scenario: The deposit is released once the pass has ended and nothing is unpaid
    Given tourist "ines.caucao@example.com" has a DAY pass first unlocked yesterday with its deposit held
    When the deposits are settled
    Then a deposit of 20.00 is RELEASED for tourist "ines.caucao@example.com"
    And nothing was taken from the deposit of tourist "ines.caucao@example.com"

  @BR5 @BR7 @TEST_CL-194
  Scenario: Unpaid overtime is taken from the deposit and the rest is released
    Given tourist "ines.caucao@example.com" has a DAY pass first unlocked yesterday with its deposit held
    And tourist "ines.caucao@example.com" has an unpaid overtime charge of 3.00 on that pass
    When the deposits are settled
    Then 3.00 was taken from the deposit of tourist "ines.caucao@example.com"
    And the overtime charge of tourist "ines.caucao@example.com" is PAID

  @BR5 @TEST_CL-195
  Scenario Outline: Overtime is charged when the trip ends, only beyond the maximum duration and its grace period
    Given tourist "rui.excesso@example.com" has bought a DAY pass with card "pm_card_visa"
    And tourist "rui.excesso@example.com" has been riding vehicle "OT-003" with what they bought for <minutes> minutes, now 5 metres from hub "HUB-OT"
    When tourist "rui.excesso@example.com" ends the trip of vehicle "OT-003"
    Then the trip end is accepted
    And tourist "rui.excesso@example.com" was charged <cost> for overtime

    Examples:
      | minutes | cost |
      | 120     | 0.00 |
      | 125     | 0.00 |
      | 126     | 1.20 |
      | 150     | 6.00 |

  @BR5 @TEST_CL-196
  Scenario Outline: A booked trip is charged overtime beyond the booking's end and its grace period
    Given tourist "rui.excesso@example.com" has bought a DAY pass with card "pm_card_visa"
    And tourist "rui.excesso@example.com" booked vehicle "OT-004" for 30 minutes and has been riding it for <minutes> minutes, now 5 metres from hub "HUB-OT"
    When tourist "rui.excesso@example.com" ends the trip of vehicle "OT-004"
    Then the trip end is accepted
    And tourist "rui.excesso@example.com" was charged <cost> for overtime

    Examples:
      | minutes | cost |
      | 35      | 0.00 |
      | 36      | 1.20 |
      | 40      | 2.00 |

  @BR5 @TEST_CL-197
  Scenario: A declined overtime charge does not stop the trip from ending and stays unpaid
    Given tourist "rui.excesso@example.com" has bought a DAY pass with card "pm_card_visa"
    And tourist "rui.excesso@example.com" has been riding vehicle "OT-005" with what they bought for 130 minutes, now 5 metres from hub "HUB-OT"
    And the card of tourist "rui.excesso@example.com" now declines
    When tourist "rui.excesso@example.com" ends the trip of vehicle "OT-005"
    Then the trip end is accepted
    And the overtime charge of tourist "rui.excesso@example.com" is UNPAID
