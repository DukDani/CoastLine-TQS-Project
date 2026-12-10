@CL-47
Feature: Season calendar
  As the municipality manager
  I want to define the season calendar
  So that every date has exactly one season and prices and caps follow it

  # Rule BR8: every date belongs to exactly one season. Periods cannot overlap, both ends of a period are included,
  # and a date outside every period is LOW. The manager works through the API. Calendar periods are set in 2031,
  # clear of the seeded calendar. The zone caps of the same story (CL-47) are in zone_caps.feature.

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
