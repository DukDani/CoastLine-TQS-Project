@CL-39 @BR1
Feature: Sign up and log in as a tourist
  As a tourist
  I want to sign up with my email and log in
  So that I can start riding without an institutional account

  # BR1: users under 16 cannot register. Age is counted in whole years on the day of sign-up.
  # Emails are compared ignoring case. Test data is synthetic (example.com addresses).
  # Not covered here: roles and per-role access (US1.2).

  @TEST_CL-115
  Scenario: A tourist signs up with a new email
    When a tourist signs up with email "ana@example.com", password "Coastline-2026" and age 30
    Then the sign-up is accepted
    And a tourist account exists for "ana@example.com"

  @TEST_CL-114
  Scenario: An email that is already registered is refused
    Given a tourist account exists with email "rui@example.com" and password "Coastline-2026"
    When a tourist signs up with email "RUI@example.com", password "Outra-Pass-1" and age 25
    Then the sign-up is refused because the email is already registered

  @TEST_CL-112
  Scenario Outline: Only tourists aged 16 or over can sign up (BR1)
    When a tourist signs up with email "<email>", password "Coastline-2026" and age <age>
    Then the sign-up is <result>

    Examples:
      | email                 | age | result                                  |
      | idade15@example.com   | 15  | refused because the tourist is under 16 |
      | idade16@example.com   | 16  | accepted                                |

  @TEST_CL-116
  Scenario: A tourist who turns 16 tomorrow is still refused (BR1)
    When a tourist who turns 16 tomorrow signs up with email "amanha@example.com" and password "Coastline-2026"
    Then the sign-up is refused because the tourist is under 16

  @TEST_CL-113
  Scenario: A registered tourist logs in
    Given a tourist account exists with email "eva@example.com" and password "Coastline-2026"
    When the tourist logs in with email "eva@example.com" and password "Coastline-2026"
    Then the login is accepted and returns an access token

  @TEST_CL-111
  Scenario Outline: Wrong credentials are refused without saying which part is wrong
    Given a tourist account exists with email "eva@example.com" and password "Coastline-2026"
    When the tourist logs in with email "<email>" and password "<password>"
    Then the login is refused

    Examples:
      | email                | password       |
      | eva@example.com      | Errada-2026    |
      | ninguem@example.com  | Coastline-2026 |
