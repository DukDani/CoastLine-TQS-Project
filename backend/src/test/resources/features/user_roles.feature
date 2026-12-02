@CL-40
Feature: Assign roles to users
  As an admin
  I want to assign roles (operator, technician, municipality manager)
  So that each person sees only their own functions

  # Every account starts as a tourist (US1.1). Only an admin changes roles, and the admin role itself
  # cannot be handed out through the API. A new role applies from the user's next login, because the
  # role travels inside the access token. Test data is synthetic (example.com addresses).
  # The operator endpoint used here is "change a vehicle's state" (US2.3, CL-50).

  Background:
    Given vehicle "RL-001" is in state AVAILABLE

  Scenario: A tourist cannot use an operator endpoint
    Given a "TOURIST" account exists with email "turista@example.com" and password "Coastline-2026"
    When "turista@example.com" logs in with password "Coastline-2026" and changes vehicle "RL-001" to state MAINTENANCE
    Then the request is forbidden
    And vehicle "RL-001" should be in state AVAILABLE

  Scenario: Without logging in, an operator endpoint asks for authentication
    When someone who is not logged in changes vehicle "RL-001" to state MAINTENANCE
    Then the request needs authentication
    And vehicle "RL-001" should be in state AVAILABLE

  Scenario: An operator can use an operator endpoint
    Given a "OPERATOR" account exists with email "operador@example.com" and password "Coastline-2026"
    When "operador@example.com" logs in with password "Coastline-2026" and changes vehicle "RL-001" to state MAINTENANCE
    Then the change is accepted
    And vehicle "RL-001" should be in state MAINTENANCE

  Scenario Outline: An admin assigns a staff role to a tourist
    Given a "ADMIN" account exists with email "admin@example.com" and password "Coastline-2026"
    And a "TOURIST" account exists with email "rita@example.com" and password "Coastline-2026"
    When "admin@example.com" with password "Coastline-2026" assigns role "<role>" to "rita@example.com"
    Then the role is assigned
    And "rita@example.com" has role "<role>" after logging in with password "Coastline-2026"

    Examples:
      | role                 |
      | OPERATOR             |
      | TECHNICIAN           |
      | MUNICIPALITY_MANAGER |

  Scenario: A tourist made operator can then use the operator endpoint
    Given a "ADMIN" account exists with email "admin@example.com" and password "Coastline-2026"
    And a "TOURIST" account exists with email "rita@example.com" and password "Coastline-2026"
    When "admin@example.com" with password "Coastline-2026" assigns role "OPERATOR" to "rita@example.com"
    And "rita@example.com" logs in with password "Coastline-2026" and changes vehicle "RL-001" to state MAINTENANCE
    Then the change is accepted

  Scenario: Only an admin can assign roles
    Given a "OPERATOR" account exists with email "operador@example.com" and password "Coastline-2026"
    And a "TOURIST" account exists with email "rita@example.com" and password "Coastline-2026"
    When "operador@example.com" with password "Coastline-2026" assigns role "OPERATOR" to "rita@example.com"
    Then the request is forbidden
    And "rita@example.com" has role "TOURIST" after logging in with password "Coastline-2026"

  Scenario: The admin role cannot be assigned through the API
    Given a "ADMIN" account exists with email "admin@example.com" and password "Coastline-2026"
    And a "TOURIST" account exists with email "rita@example.com" and password "Coastline-2026"
    When "admin@example.com" with password "Coastline-2026" assigns role "ADMIN" to "rita@example.com"
    Then the role assignment is refused as invalid
    And "rita@example.com" has role "TOURIST" after logging in with password "Coastline-2026"

  Scenario: A role cannot be assigned to an account that does not exist
    Given a "ADMIN" account exists with email "admin@example.com" and password "Coastline-2026"
    When "admin@example.com" with password "Coastline-2026" assigns role "OPERATOR" to "ninguem@example.com"
    Then the role assignment is refused because the account does not exist
