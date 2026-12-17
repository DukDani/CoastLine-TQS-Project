---
title: "CoastLine: product specification report"
subtitle: "Teste e Qualidade de Software, Group 35, Iteration 5 (final)"
author:
  - "Daniel Duque (NMEC ______)"
  - "Guilherme Martins (NMEC ______)"
  - "Pedro Rocha (NMEC ______)"
date: "v2026-12-16"
lang: en
toc: true
toc-depth: 2
numbersections: true
geometry: margin=2.4cm
fontsize: 10pt
colorlinks: true
---

# Introduction

## Overview of the project

CoastLine is the group project for Teste e Qualidade de Software at the Universidade de Aveiro. It is an MVP of a
light-mobility fleet-as-a-service platform, and quality engineering is part of it from the start: continuous
testing, CI/CD and critical use of AI assistants, all tracked in Jira and Xray.

CoastLine helps tourists get around a coastal town whose population grows sharply in summer. Under a municipal
concession, a specialized operator runs a fleet of e-bikes, e-scooters, cargo bikes and adapted bikes between hubs at
key points such as the beach, the historic center, the marina and the main transport stops. Visitors sign up as
guests, with no institutional account. They buy a single trip, a day pass or a multi-day pass, and ride short trips
between hubs.

Our concretization of the generic theme is a **municipal concession focused on tourist transport**. The operator
manages the fleet and its maintenance under an SLA that is stricter in high season. The municipality sets the rules
of use (season calendar, caps per zone, speed limits, maximum trip duration) and follows the service through KPIs.
What sets CoastLine apart is seasonality: prices, zone caps and SLA deadlines change with the season.

## Known limitations

All 16 user stories of the MVP (section 2.2) are implemented. The table lists what was planned or could be expected
and is not there.

| Not implemented | Why, and what exists instead |
|------------------------------|----------------------------------------------------------------|
| Suggested tourist routes and demand-based rebalancing | Planned as extensions if time allowed. The core stories and their tests came first |
| Vehicles slowing down on their own in a zone | It belongs to the vehicle's firmware. The platform stores and publishes the limits (BR12); telemetry carries no speed, so riders over the limit are not flagged |
| Tourists reporting a problem, and a photo at the end of a trip | Faults come from telemetry, and the operator opens the ticket |
| Alerts for SLA breaches | Technicians see their tickets ordered by deadline, and a late closure is recorded as a breach. Nothing is sent before the deadline |
| Cancelling a booking | An unused booking expires 15 minutes after its start (BR11) |
| Caps that change with the time of day, and editing a registered hub | Caps change with the season only. Hubs can be registered and moved between zones |
| Editing pass prices in the web UI | The price of each product and season is data, changed through a database migration |
| One high season for everything | The maintenance SLA uses its own configured high season (15 June to 15 September), not the municipality's calendar |
| Exporting KPIs, and the monthly settlement with the operator | The KPI page shows the figures for any period of up to 366 days. Invoicing is out of scope |
| Map, QR code, phone sign-up | The web UI lists vehicles by hub and type; accounts use an email |
| A single interface language | Most pages are in English, but the rides and maintenance pages still have text in Portuguese |
| HTTPS on the deployed application | The department VM serves HTTP inside the university network |
| Deposits longer than about 7 days with Stripe | Stripe lets an uncaptured hold lapse. It can affect a 7-day pass, whose deposit is settled after its last day |

The values of the business rules in section 3.2 are the team's own choices for a fictional town.

## References and resources

- [Spring Boot](https://docs.spring.io/spring-boot/reference/) and Java 21 for the backend and the simulator;
  [React](https://react.dev/) and [Vite](https://vite.dev/) for the web UI.
- [Testcontainers](https://java.testcontainers.org/), [Cucumber](https://cucumber.io/docs/),
  [Playwright](https://playwright.dev/) and [k6](https://grafana.com/docs/k6/) for the tests.
- [Jira](https://coastlinetqs.atlassian.net/jira/software/projects/CL/summary) with Xray for project and test
  management.
- [Stripe test mode](https://docs.stripe.com/testing) as the payment sandbox.
- [GBFS](https://gbfs.org) (General Bikeshare Feed Specification), studied for a possible open-data feed that was not
  built.
- [Open Mobility Foundation MDS](https://github.com/openmobilityfoundation/mobility-data-specification), Policy API:
  the inspiration for zone caps and parking rules.
- Grudin, J. and Pruitt, J. (2002), *Personas, participatory design and product development*: the basis for the
  personas and scenarios.

# Product concept and requirements

## Vision statement

CoastLine solves a seasonal mobility problem. In summer, a coastal town fills with visitors who need short trips
between the beach, the historic center and the marina, while public transport is crowded and the municipality wants
fewer cars in the center. Visitors do not want to own or rent a vehicle for their whole stay, and the municipality
does not want to run a fleet itself.

CoastLine gives tourists on-demand vehicles at hubs across town:

- guest sign-up in a few steps;
- passes priced by season;
- booking ahead or unlocking straight away;
- parking only at hubs, so the promenade stays clear.

The operator gets the fleet status per hub and maintenance tickets with SLA deadlines that tighten in high season.
The municipality configures the season calendar, the zone caps, the speed limits and the maximum trip duration, and
follows utilization and availability through KPIs.

Compared with generic shared-scooter apps, CoastLine is built around one municipal contract and around seasonality:
the same rules apply different caps, prices and SLAs depending on the date. The concept came from the course's
"municipal concession" and "tourist mobility" examples, narrowed to tourist transport only. It did not change during
the project; what changed is the order in which stories were delivered (section 2.3).

**Money flow.** Tourists pay through the platform for the time they choose; the revenue belongs to the municipality,
which sets the seasonal prices. The municipality pays the operator a monthly service fee per vehicle in service
(€50 in low and mid season, €70 in high season), covering vehicles, maintenance, rebalancing and insurance. The fee
is reduced when the service misses the SLA: 2 % for each percentage point of availability below 95 % (at most 20 %),
and €25 for each maintenance ticket closed after its deadline. CoastLine records the data behind this settlement: the
KPI page shows availability (US8.1) and each ticket records whether it was closed late (US6.2). Calculating the fee
and issuing invoices are out of scope.

## Personas and scenarios

### Personas {-}

**Lena Hoffmann, tourist (end user).** 29, UX designer from Munich, on a 5-day summer holiday in the town. Speaks
German and English, no Portuguese.

- Wants to move between the beach, the old town and the marina without waiting for buses or paying for taxis.
- Comfortable with apps, but dislikes creating accounts and hates surprise charges. Pays by card only.
- Frustration: in other cities she found scooters dead or parked nowhere near where she was going.

**Marta Silva, fleet operator.** 35, operations lead at the operator that runs the town's concession; has worked in
logistics for 10 years.

- Manages about 200 vehicles across 12 hubs; doubles the field team from June to September.
- Needs to see fleet status per hub at a glance and keep maintenance within the contracted SLA, which is stricter in
  high season.
- Frustration: SLA penalties when broken vehicles are reported late or tickets sit unassigned.

**Tiago Ramos, field technician.** 24, seasonal technician hired for the summer, works with a van and a tablet.

- Swaps batteries, repairs vehicles at hubs and closes tickets on the go.
- Needs a clear list of assigned tickets ordered by SLA deadline.

**Helena Costa, municipality mobility manager (client).** 48, head of the municipality's mobility office.

- Responsible for the concession contract: wants fewer cars in the center in summer and no scooters cluttering the
  promenade.
- Sets the season calendar, zone caps, speed limits and maximum trip duration, and reports KPIs to the town council
  every quarter.
- Frustration: complaints from residents about vehicles parked outside hubs and riders speeding on the beachfront.

### Scenarios {-}

The scenarios describe the delivered product. Iteration 5 removed the details that were not built (section 1.2).

**S1: Lena explores the town with a day pass.** Lena arrives by bus on a July morning and sees a CoastLine hub next to
the stop. She opens the web app on her phone and signs up with her email in under a minute. The app shows that a
single trip costs €2.50 and a day pass €9; she plans several trips, so she buys the day pass with her card.

She picks an e-scooter at the hub and unlocks it, which starts her pass and places a €20 deposit hold on the card. She
rides to the old town and ends the trip at the hub there. In the evening she rides to the marina; the marina hub is
full, so the app refuses to end the trip there and points her to a hub 150 m away. At 23:59 her pass ends and the
deposit hold is released; her dashboard lists her trips and €9 charged.

**S2: Marta keeps the fleet ready for a summer weekend.** On Friday morning Marta opens the Operations page: 12 hubs,
186 vehicles available, 9 in maintenance. Six scooters at the beach hub dropped below 15 % battery, so telemetry has
moved them to maintenance and they cannot be booked. She opens a battery-swap ticket for each one and assigns them to
Tiago; because it is high season, the SLA deadline is 4 hours. She also registers 20 new e-bikes that arrived for
August at the marina hub; they are available straight away.

**S3: Tiago closes tickets in the field.** Tiago opens his ticket list on his tablet, ordered by SLA deadline. He drives
to the beach hub, swaps the six batteries and closes the six tickets; each scooter becomes available again. Next is an
e-bike that reported a brake failure. He cannot fix it on site, so he leaves the ticket open: the bike stays in
maintenance and nobody can book it.

**S4: Helena prepares the summer season.** In May, Helena opens the Seasonal rules page and defines the season calendar:
high season from 15 June to 15 September, with the town festival weekend in August as its own season. For high season
she raises the beach zone cap from 30 to 60 vehicles, keeps the old-town cap at 25 and sets the promenade speed limit
to 15 km/h. At the end of July she opens the KPI page and picks the month: utilization, availability against the 97 %
target, trips per day and average repair time. She takes the figures to the council meeting.

### User stories {-}

Each story links to its Jira issue, which holds the acceptance criteria.

| Story | As a... | I want... | So that... |
|--------------|-------------|-------------------------------------------|------------------------------|
| **E1** | | **Tourist onboarding and identity** | |
| US1.1 [CL-39](https://coastlinetqs.atlassian.net/browse/CL-39) | tourist | to sign up with my email and log in | I can start riding without an institutional account |
| US1.2 [CL-40](https://coastlinetqs.atlassian.net/browse/CL-40) | admin | to assign roles (operator, technician, municipality manager) | each person sees only their own functions |
| **E2** | | **Passes and payments** | |
| US2.1 [CL-41](https://coastlinetqs.atlassian.net/browse/CL-41) | tourist | to compare and buy a single trip, day pass or multi-day pass with my card | I can ride straight away |
| US2.2 [CL-42](https://coastlinetqs.atlassian.net/browse/CL-42) | tourist | a deposit held while my pass is active and overtime charged only beyond the allowed time | charges are fair and predictable |
| **E3** | | **Vehicle discovery and trips** | |
| US3.1 [CL-43](https://coastlinetqs.atlassian.net/browse/CL-43) | tourist | to see available vehicles per hub and type | I know where to go |
| US3.2 [CL-44](https://coastlinetqs.atlassian.net/browse/CL-44) | tourist | to unlock a vehicle now or book one for later | it is ready when I need it |
| US3.3 [CL-45](https://coastlinetqs.atlassian.net/browse/CL-45) | tourist | to end my trip at a hub | I stop being charged |
| US3.4 [CL-46](https://coastlinetqs.atlassian.net/browse/CL-46) | tourist | a dashboard with my active and past trips, passes and charges | I can track what I spend |
| **E4** | | **Seasonal rules and zones** | |
| US4.1 [CL-47](https://coastlinetqs.atlassian.net/browse/CL-47) | municipality manager | to define the season calendar and the vehicle cap per zone for each season | busy areas are not cluttered in summer |
| US4.2 [CL-48](https://coastlinetqs.atlassian.net/browse/CL-48) | municipality manager | to set speed limits per zone and the maximum trip duration | the service follows town rules |
| **E5** | | **Fleet and hub management** | |
| US5.1 [CL-49](https://coastlinetqs.atlassian.net/browse/CL-49) | operator | to register hubs and vehicles and see fleet status | I can manage the fleet at a glance |
| US5.2 [CL-50](https://coastlinetqs.atlassian.net/browse/CL-50) | operator | to change a vehicle's state (activate, deactivate, maintenance, retire) | only usable vehicles are offered |
| **E6** | | **Maintenance and seasonal SLA** | |
| US6.1 [CL-51](https://coastlinetqs.atlassian.net/browse/CL-51) | operator | to open a maintenance ticket with a season-based SLA deadline and assign it to a technician | repairs meet the contract |
| US6.2 [CL-52](https://coastlinetqs.atlassian.net/browse/CL-52) | technician | my tickets ordered by SLA deadline and to close them when done | I fix the most urgent first |
| **E7** | | **Telemetry integration** | |
| US7.1 [CL-53](https://coastlinetqs.atlassian.net/browse/CL-53) | system | to ingest battery, position and status from the fleet simulator | vehicle state stays current |
| **E8** | | **KPIs and monitoring** | |
| US8.1 [CL-54](https://coastlinetqs.atlassian.net/browse/CL-54) | municipality manager | business KPIs (utilization, availability against the SLA, trips per day, time to repair) and technical metrics (latency, error rate, telemetry lag) | I can report on the service |

## Project roadmap and priorities

Each iteration is a Jira sprint. The dates are those of the sprints.

![Roadmap: the five iterations](diagrams/roadmap.png){width=100%}

| Iteration | Stories delivered | Quality engineering and DevOps |
|------|---------------------------------------|------------------------------------------|
| I1 | Personas, epics and stories; architecture proposal; walking skeleton from the simulator to the web UI | Core tools chosen; first CI workflow |
| I2 | US3.1 available vehicles, US5.2 vehicle lifecycle, US7.1 telemetry ingestion | Quality gate in CI, Xray, SLOs defined, QA Manual v1 |
| I3 | US1.1 sign-up, US1.2 roles, US3.2 unlock and book, US5.1 hubs and fleet status, US8.1 KPIs | Continuous deployment to the VM, pull request rules, Playwright, hosted Swagger UI |
| I4 | US2.1 passes, US3.3 end of trip, US3.4 tourist dashboard, US4.1 season calendar and caps, US6.1 and US6.2 maintenance | Representative data, k6 tests of the SLOs, stress and soak, accessibility, pairwise, image scanning, basic observability |
| I5 | US2.2 deposit and overtime, US4.2 speed limits and maximum duration | Staging environment, Grafana dashboard with SLO alerts, final reports, AI analysis, presentation, v1.0 |

**What changed from the plan.** I2 was planned with nine stories and delivered three. Sign-up, roles, booking and hubs
moved to I3; end of trip and the season calendar moved to I4. KPIs (US8.1) came forward from I4 to I3. Deposits (US2.2)
and town rules (US4.2), planned for I3, moved to I5 because they build on passes, trips and zones.

# Domain model and rules

## Conceptual model

The model shows the concepts the product manages, with their main attributes. It is a logical view, not the database
schema. Dashed lines are rules looked up at the moment they are needed, rather than stored links.

![Domain model](diagrams/domain-model.png){width=100%}

- An **account** has one role: tourist, operator, technician, municipality manager or admin. Only tourists book, ride
  and buy passes; only technicians have tickets assigned.
- A **pass** is a product (single trip, day, 3-day or 7-day) bought at the price of the day's season. Its validity
  starts at the first unlock (BR6). Each trip uses one pass, and the pass's **deposit** is held from that first unlock.
- A **trip** may come from a **booking**, whose end then limits the free time. Time beyond the limit becomes an
  **overtime charge** (BR5). A trip keeps the maximum duration that was in force when it ended.
- A **hub** may belong to one **zone**. A zone has one cap for each of the four seasons, and a speed limit of its own or
  the default of the **trip rules**.
- The **season periods** form the calendar. A date outside every period is in low season, so each date has exactly one
  season (BR8).
- A **telemetry reading** updates its vehicle and is not stored. **Status changes** are stored, and the KPIs are
  calculated from them.

## Business rules

Each rule has an ID, its parameters with explicit boundary values, and the tests that cover it. Gherkin scenarios carry
the rule ID as a tag (for example, `@BR3`) and the key of their Xray Test, so every acceptance criterion can be traced
to its tests. The QA Manual (section 2.3) has the coverage in detail.

| ID | Rule | Parameters and boundaries | Covered by |
|------|------------------------------|------------------------------------|--------------------------|
| BR1 | Minimum user age to register | 16: one day short of 16 is refused, 16 today is accepted | Unit; Gherkin `@BR1` (US1.1) |
| BR2 | A vehicle with low battery or a fault cannot be booked or unlocked, and telemetry moves it to maintenance if it is available | 15 %: 14 % moves it to maintenance, 15 % keeps it available; any fault moves it | Unit; AMQP integration; `@BR2` (US3.1, US3.2, US7.1) |
| BR3 | A trip cannot end at a hub that is at its capacity, or in a zone at its cap for the current season | Beach zone 30 in low, 40 in mid, 60 in high season: the 60th is accepted, the 61st refused with the nearest hub that has space | Unit, pairwise; integration; `@BR3` (US3.3, US4.1) |
| BR4 | Trips end only at hubs | Within 30 m of a hub | Unit; `@BR4` (US3.3) |
| BR5 | Maximum trip duration; time beyond it, or beyond a booking's end, is charged as overtime | 120 min by default, set by the municipality from 30 to 480. €0.20/min after a 5 min grace: 125 min is free, 126 min costs €1.20 | Unit; `@BR5` (US2.2, US3.4, US4.2) |
| BR6 | Pass validity | Day pass: first unlock to 23:59 the same day. 3-day and 7-day: to 23:59 on the last day. Single trip: one unlock | Unit; `@BR6` (US2.1) |
| BR7 | Deposit hold | €20 at the first unlock; a declined hold refuses the unlock. When the pass ends it is released, or unpaid overtime is taken from it | Unit; payment adapter integration; `@BR7` (US2.2, US3.4) |
| BR8 | Every date belongs to exactly one season, and prices and caps follow it | Low, mid, high, event; first and last day included; overlapping periods refused | Unit; integration; `@BR8` (US2.1, US4.1) |
| BR9 | One active trip per tourist | A second unlock is refused while one is active | Unit; integration; `@BR9` (US3.2) |
| BR10 | No overlapping bookings for the same vehicle | Back-to-back slots are allowed (end = next start) | Unit; integration; `@BR10` (US3.2) |
| BR11 | Unstarted bookings expire | 15 min after the start time | Unit; `@BR11` (US3.2) |
| BR12 | Speed limit by zone | 5 to 25 km/h. Beach and promenade 15, old town 10, other roads 25 | Unit; integration; `@BR12` (US4.2) |
| BR13 | Only valid vehicle lifecycle transitions are allowed | The state diagram in section 3.3 | Unit; `@BR13` (US5.2, US6.2) |
| BR14 | The SLA deadline of a ticket depends on the season | 4 h in high season, 24 h otherwise; closing after the deadline records a breach | Unit; `@BR14` (US6.1, US6.2) |

Pass prices per season:

| Product | Low | Mid | High | Event |
|------------|------:|------:|------:|------:|
| Single trip | €1.50 | €2.00 | €2.50 | €3.00 |
| Day pass | €6.00 | €7.50 | €9.00 | €11.00 |
| 3-day pass | €15.00 | €18.00 | €22.00 | €26.00 |
| 7-day pass | €28.00 | €34.00 | €40.00 | €48.00 |

## Special lifecycles

**Vehicle.** A vehicle is always in exactly one of six states. Any transition that is not in the diagram is refused
(BR13): for example, a vehicle in use cannot be retired or deactivated.

![Vehicle lifecycle](diagrams/vehicle-states.png){width=65%}

The operator cannot make the transitions that belong to bookings and trips (available to reserved or in use, reserved
to in use, in use to available); only tourists cause them, by booking, unlocking and ending trips. Telemetry never
interrupts a trip: a vehicle whose battery runs low while in use goes to maintenance when the trip ends.

**Deposit.** *Held* at the first unlock of a pass, then *released* whole or *captured* in part for unpaid overtime once
the pass ends (BR7).

**Booking.** *Booked*, then *unlocked* when it becomes a trip, or *expired* 15 minutes after its start (BR11).

# Architecture notebook

## Key requirements and constraints

These issues drive the architecture and the non-functional tests:

- **Replaceable telemetry source.** The platform reads the fleet simulator only through one integration interface, a
  message broker, behind a port and adapter, so a simulator provided by the teaching team can replace ours with no
  change to the business logic.
- **Continuous telemetry stream.** Readings keep arriving while tourists book and ride. Telemetry is processed
  asynchronously and must not slow down bookings (SLO2).
- **Consistent bookings and parking.** Two tourists may try to take the same vehicle, or the last space of a hub, at
  the same time; exactly one must succeed (BR3, BR10). The backend locks the rows involved while it decides.
- **Rules that change with the season.** Prices, zone caps and SLA deadlines depend on the date (BR8). The calendar, the
  caps, the speed limits and the maximum duration are data the municipality configures, not code.
- **External payment provider.** Passes, deposits and overtime go through a payment port, so the provider can be
  tested and replaced. A failed overtime charge never keeps a vehicle from being returned.
- **Several roles, one web UI.** Tourists, operators, technicians, the municipality and admins use the same web UI with
  role-based access, enforced by the backend.
- **Course constraints.** Spring Boot and Java 21 backend, a web UI, containers described with Docker Compose, and every
  change built and tested in CI.

## Non-functional requirements and SLOs

The team committed to these SLOs in I2. A k6 test (`tests/k6/slo.js`) checks them every night on a disposable stack,
and a missed threshold fails the run.

| ID | Objective | Metric and target | Local run, 8 Dec | Nightly run, 15 Dec |
|-------|------------------|----------------------------------|------------|------------|
| SLO1 | Booking is fast | `POST /api/bookings` p95 < 500 ms with 50 concurrent users | 108 ms | 160 ms |
| SLO2 | Telemetry is processed promptly | Time from reading to updated vehicle p95 < 5 s at 10 readings/s | 0.20 s | 0.17 s |
| SLO3 | Booking is reliable | HTTP 5xx < 1 % of valid booking requests with 50 concurrent users | 0 of 50 | 0 of 50 |

All three SLOs are met with a wide margin. Evidence: the
[nightly run of 15 December](https://github.com/DukDani/CoastLine-TQS-Project/actions/runs/49669131649) (10.28
readings/s) and the result files in `docs/qa-manual/results/`. Each run makes 50 bookings, one per virtual user, so it
checks a short peak; the stress and soak tests cover sustained load. They kept booking p95 near 6 ms at peaks of up to
400 booking flows per second, and found the limit of the test machine near 500 (QA Manual, section 5.5).

In production, the same three measurements feed the KPI page and the alerts of the observability dashboard (section
4.4).

\newpage

## Architecture view

### System architecture {-}

CoastLine is a layered **modular monolith** with **ports and adapters** (hexagonal style) at its integration points. The
web UI (presentation layer) talks to the backend only through its REST API. In the application layer, the REST API
delegates to business modules, each owning its part of the domain and its tables in the database (data layer). Telemetry
arrives through a message broker.

![Logical architecture](diagrams/architecture.png){width=100%}

| Modules | Epic | Responsibility |
|------------------------|------|------------------------------------------------------|
| `identity` | E1 | Accounts, login and roles |
| `pass`, `payment`, `billing` | E2 | Passes, their validity and deposits; the payment port; the settlement of deposits |
| `booking`, `trip`, `dashboard` | E3 | Bookings and their expiry, trips, overtime, the tourist's dashboard |
| `season`, `zone`, `rules` | E4 | Season calendar, zone caps and speed limits, maximum trip duration |
| `vehicle`, `hub` | E3, E5 | Availability, registration, vehicle lifecycle, parking at hubs |
| `maintenance` | E6 | Tickets and their SLA |
| `telemetry` | E7 | The telemetry port and its AMQP adapter |
| `kpi` | E8 | Business KPIs and technical metrics |

The modules call each other directly, inside one process and one transaction. This suits the domain: ending a trip
touches vehicles, hubs, zones, passes and charges together, and must either happen completely or not at all. The cost is
coupling: `vehicle`, `hub` and `zone` depend on one another and would have to be extracted together.

### Modules interaction {-}

The core flow: unlock, telemetry, end of trip and charge.

![Unlock, telemetry update, end of trip and charge](diagrams/ride-sequence.png){width=100%}

### External integrations {-}

| Integration | Interface and protocol | Adapter that isolates it | How it is tested |
|--------------|---------------------------|---------------------------|-------------------------------|
| Fleet simulator | AMQP 0-9-1 through RabbitMQ, topic exchange `fleet.telemetry`, JSON messages defined in `docs/telemetry-contract.md` | `telemetry.adapter.amqp` calls the port `TelemetryHandler` | Integration tests with a real broker (`TelemetryAmqpIT`), unit tests of the port, k6 for SLO2 |
| Payment provider | Stripe test mode, HTTPS | `payment.adapter.stripe` implements the port `PaymentGateway` (charge, hold, capture, release) | Adapter tests against a mock server; `StripePaymentGatewayIT` against Stripe where a test key is set |
| Payment sandbox (default) | In-process, no network | `payment.adapter.sandbox` implements the same port | Unit tests, Gherkin scenarios and end-to-end tests |

The setting `PAYMENT_PROVIDER` chooses the payment adapter. The backend refuses any Stripe key that is not a test key,
so no real card can be charged. To replace the simulator, another one only has to publish the messages of the contract;
another transport, such as MQTT, needs one new adapter. There is no external identity provider, since registration and
login are part of the platform (US1.1), and no GBFS feed.

## Deployment view

Both environments run on the department VM `deti-tqs-17.ua.pt`, as two isolated Docker Compose projects.

![Deployment](diagrams/deployment.png){width=100%}

| | Staging | Production |
|----------------|--------------------------------|--------------------------------|
| Deployed from | every push to `Dev` that passes CI | every push to `main` that passes CI |
| Address | `http://deti-tqs-17.ua.pt:8081` | `http://deti-tqs-17.ua.pt` |
| Compose files | `docker-compose.yml` with the `prod` and `staging` overrides | `docker-compose.yml` with the `prod` and `observability` overrides |
| Data | representative data; can be reset | representative data; kept |

The addresses answer inside the university network or its VPN. GitHub's own runners cannot reach that network, so the
deploy jobs run on a self-hosted runner installed on the VM. Each job builds the images, starts the stack, waits for
every container to be healthy and runs a smoke test, which also checks that the running commit is the one just built.

- **Entry point.** nginx serves the built web UI on the only published port and forwards `/api`, the API documentation,
  `/actuator/health` and `/actuator/info` to the backend. PostgreSQL, RabbitMQ and the backend are not reachable from
  outside the VM.
- **Secrets** are kept in an environment file per environment on the VM, outside the repository.
- **Data.** The deployed stacks load synthetic data: 12 hubs, 200 vehicles, 800 tourists and about 38,000 trips since 1
  April 2026, so the KPI page has a full season to show.
- **Observability** (production). Prometheus collects metrics from the backend, the broker and the VM. Grafana shows them
  at `/grafana/`, with alerts on the SLOs (QA Manual, section 4.3).
- **Development.** `docker compose up --build` starts the five application containers locally, with the web UI on the
  Vite dev server at port 5173.

# API for developers

The REST API is organized around resources and exchanges JSON. It is documented with OpenAPI: every operation has a
summary, a description and a tag, which an integration test enforces.

- Hosted Swagger UI: <http://deti-tqs-17.ua.pt/swagger-ui.html> (university network or VPN)
- Local Swagger UI: <http://localhost:8080/swagger-ui.html>

| Resource | Operations | Who |
|----------------------------|-----------------------------------------------|--------------------------|
| `/api/auth` | `POST /signup`, `POST /login`, `GET /me` | Public; `me` needs a token |
| `/api/admin/users` | `GET`; `PUT /{email}/role` | Admin |
| `/api/vehicles` | `GET /available` (filters `hub`, `type`) | Public |
| | `GET`: the full fleet | Operator, technician, admin |
| | `POST`; `PUT /{code}/status` | Operator, admin |
| `/api/fleet/status` | `GET`: vehicles per hub and state | Operator, admin |
| `/api/hubs` | `GET`; `POST` (operator and admin only) | Operator, municipality manager, admin |
| `/api/bookings` | `GET`, `POST`; `POST /{id}/unlock` | Tourist |
| `/api/trips` | `GET`, `POST`; `GET /{id}`; `POST /{id}/end` | Tourist |
| `/api/passes` | `GET /offers` (public); `GET`, `POST` | Tourist |
| `/api/dashboard` | `GET`: trips, pass and charges | Tourist |
| `/api/maintenance` | `GET /technicians`, `POST /tickets` | Operator, admin |
| | `GET /tickets`; `PATCH /tickets/{id}/complete` | Technician |
| `/api/seasons/periods` | `GET`, `POST`; `PUT /{id}`, `DELETE /{id}` | Municipality manager, admin |
| `/api/zones` | `GET`, `POST`; `PUT /{code}`; `PUT /{code}/speed-limit`; `PUT` and `DELETE /{code}/hubs/{hub}` | Municipality manager, admin |
| `/api/rules` | `GET` (public); `PUT` | Municipality manager, admin |
| `/api/kpis` | `GET` (`from`, `to`, optional `season`) | Municipality manager, admin |

**Conventions**

- **Authentication.** `POST /api/auth/login` returns a token valid for one hour, sent as `Authorization: Bearer <token>`.
  Without a token a protected operation answers 401; with another role, 403.
- **Errors** use the problem detail format (RFC 9457), with a readable `detail`. 400 is invalid input, 402 a missing
  pass or a declined card, 404 an unknown resource, 409 a conflict with a business rule, and 502 an unavailable payment
  provider.
- **Extra fields on conflicts.** An end of trip refused because the hub or zone is full carries `suggestedHub`, the
  nearest hub with space, so a client can guide the rider.
- **Formats.** Amounts are integers in euro cents, instants are ISO 8601 in UTC, and dates are `YYYY-MM-DD`. Dates and
  pass validity follow Lisbon time.
- **Actions.** Unlocking and ending a trip are `POST` sub-resources, because they change several resources at once.
