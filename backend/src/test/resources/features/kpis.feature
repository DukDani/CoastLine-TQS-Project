@CL-54
Feature: Business KPIs and technical metrics
  As a municipality manager
  I want business KPIs and technical metrics for a period
  So that I can report on the service

  Scenario: A municipality manager sees the KPIs for a period and season, with the SLO targets
    When the municipality manager asks for the KPIs from "2026-06-15" to "2026-09-15" for season "HIGH"
    Then the KPI report is returned for season "HIGH"
    And the report shows an availability target of 97 %
    And the report shows the SLO targets of 500 ms for booking latency and 5 s for telemetry lag

  Scenario: A finished trip counts in today's KPIs
    Given an operator has registered vehicle "KP-001" at hub "HUB-CENTRO"
    And tourist "kpi.turista@example.com" has ridden vehicle "KP-001" and ended the trip
    When the municipality manager asks for today's KPIs
    Then the KPI report is returned for season "CUSTOM"
    And today's report has completed trips and some utilization

  Scenario: An admin can also see the KPIs
    When a "ADMIN" asks for the KPIs from "2026-06-15" to "2026-09-15"
    Then the KPI report is returned for season "CUSTOM"

  Scenario Outline: Other roles cannot see the KPIs
    When a "<role>" asks for the KPIs from "2026-06-15" to "2026-09-15"
    Then the KPI request is forbidden

    Examples:
      | role       |
      | TOURIST    |
      | OPERATOR   |
      | TECHNICIAN |

  Scenario: Someone who is not logged in cannot see the KPIs
    When someone who is not logged in asks for the KPIs from "2026-06-15" to "2026-09-15"
    Then the KPI request needs authentication

  Scenario: A period that ends before it starts is refused
    When the municipality manager asks for the KPIs from "2026-09-15" to "2026-06-15" for season "CUSTOM"
    Then the KPI request is refused as invalid
