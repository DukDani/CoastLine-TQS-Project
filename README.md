# CoastLine — TQS Project (Group 35)

[![CI](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/ci.yml/badge.svg)](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/ci.yml)

## 1. Project abstract

**CoastLine** is a light-mobility *fleet-as-a-service* platform that helps tourists get around a
coastal town whose population grows sharply in summer. Under a municipal concession, a specialized
operator runs a fleet of e-bikes, e-scooters, cargo bikes and adapted bikes between hubs at the beach, the historic center, the
marina and the main transport stops. Visitors sign up as guests, buy a single trip, a day pass or a
multi-day pass, and ride short trips between hubs. All names (town, operator, people) are fictional.

> **Concretization:** municipal concession focused on tourist transport. The operator keeps the fleet
> and its maintenance within an SLA that is stricter in high season; the municipality sets the rules of
> use (season calendar, caps per zone, speed limits, maximum trip duration) and follows the service through KPIs.
> What sets CoastLine apart is seasonality: prices, zone caps and SLA deadlines change automatically
> with the season. Details in the [Product Specification report](docs/CoastLine-%20Product%20Specs%20report%20(Final)%20-%20G35.pdf).

### Architecture

![Logical architecture](docs/product-spec/diagrams/architecture.png)

| Module | Tech | Purpose |
|---|---|---|
| [`backend/`](backend) | Spring Boot 4 · Java 21 · PostgreSQL · Flyway | REST API and business modules |
| [`frontend/`](frontend) | React 19 · Vite · Tailwind | Web UI for users, operators and the client |
| [`simulator/`](simulator) | Spring Boot 4 · Java 21 | Fleet telemetry simulator, publishes to RabbitMQ |
| RabbitMQ | `rabbitmq:4-management` | Integration interface for telemetry ([contract](docs/telemetry-contract.md)) |

A modular monolith with ports and adapters at its integration points: telemetry arrives over RabbitMQ through one
adapter, and payments go through a port with a sandbox and a Stripe test-mode adapter. nginx serves the web UI and
proxies the API. The [Product Specification report](docs/CoastLine-%20Product%20Specs%20report%20(Final)%20-%20G35.pdf), section 4, has the full architecture.

### Status

All 16 user stories of the MVP are implemented and covered by Gherkin scenarios. The known limitations are listed in
section 1.2 of the Product Specification report.

## 2. Project team

| Name | Student number | Role |
|---|---|---|
| Daniel Duque | 124880 | Team Coordinator |
| Guilherme Martins | 125260 | Product Owner |
| Pedro Rocha | 125296 | DevOps Master |

All members are developers. The team was formed with four members, but the fourth never joined, so the three members
share the QA Engineer's duties.

## 3. Project bookmarks

| Resource | Link |
|---|---|
| Jira backlog | [CL project (coastlinetqs.atlassian.net)](https://coastlinetqs.atlassian.net/jira/software/projects/CL/summary) |
| Xray test plan | [CL-93](https://coastlinetqs.atlassian.net/browse/CL-93) (CI imports the Cucumber results on every push to `main`) |
| Static analysis (SonarCloud) | [backend](https://sonarcloud.io/project/overview?id=coastline-tqs_coastline-backend) · [simulator](https://sonarcloud.io/project/overview?id=coastline-tqs_coastline-simulator) (private projects: members of the `coastline-tqs` organization) |
| API documentation (Swagger UI) | Deployed: http://deti-tqs-17.ua.pt/swagger-ui.html · Local: http://localhost:8080/swagger-ui.html |
| Observability dashboard (Grafana) | http://deti-tqs-17.ua.pt/grafana/ (UA network or VPN) |
| Deployed application | http://deti-tqs-17.ua.pt (UA network or VPN) |
| Staging (`Dev`) | http://deti-tqs-17.ua.pt:8081 (UA network or VPN) |
| CI and nightly test runs | [CI](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/ci.yml) · [E2E](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/e2e.yml) · [Performance](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/performance.yml) |
| Product Specification report | [PDF](docs/CoastLine-%20Product%20Specs%20report%20(Final)%20-%20G35.pdf) · [source](docs/product-spec/product-spec.md) |
| QA Manual | [PDF](docs/CoastLine-%20QA%20Manual%20(Final)%20-%20G35.pdf) · [source](docs/qa-manual/qa-manual.md) |

## Quick start

Requires Docker.

```bash
docker compose up --build        # optional: cp .env.example .env to override credentials
```

| Service | URL |
|---|---|
| Frontend | http://localhost:5173 (sign up at `/signup`, log in at `/login`) |
| Public vehicle catalogue | http://localhost:8080/api/vehicles/available |
| Internal fleet API (operator, admin or technician) | http://localhost:8080/api/vehicles |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/actuator/health |
| RabbitMQ management | http://localhost:15672 (`coastline` / `coastline`) |

> If you ran an older version of the stack, reset volumes once with `docker compose down -v`
> (the RabbitMQ user and DB schema management changed).

### Running modules locally

```bash
# backend (needs Postgres + RabbitMQ: docker compose up database rabbitmq)
cd backend && ./mvnw spring-boot:run
./mvnw test       # unit tests only
./mvnw verify     # unit + integration tests (Testcontainers, needs Docker) + coverage

# simulator
cd simulator && ./mvnw spring-boot:run

# frontend
cd frontend && npm ci && npm run dev
npm run lint && npm run build   # lint and type check, as in CI
```

### Other tests

| Tests | Where | How to run |
|---|---|---|
| Acceptance (Gherkin, Cucumber) | [`backend/src/test/resources/features`](backend/src/test/resources/features) | Part of `./mvnw verify` in `backend/` |
| End to end and accessibility (Playwright, axe) | [`e2e/`](e2e) | Against a running stack: `cd e2e && npm ci && npx playwright install chromium && npm test`. See [`e2e/README.md`](e2e/README.md) |
| SLOs, stress and soak (k6) | [`tests/k6`](tests/k6) | From the [Performance](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/performance.yml) workflow ("Run workflow"); it also runs the SLO test every night |

The QA Manual, section 5, describes the test strategy and the latest results.

### Reports

Both reports are written in Markdown and built into the PDFs in [`docs/`](docs) with Docker:

```bash
bash docs/build-reports.sh
```

## Deployment

Every push to `main` that passes CI is deployed to the department VM `deti-tqs-17.ua.pt` by the
`deploy` job in [`ci.yml`](.github/workflows/ci.yml). The job runs on a self-hosted GitHub Actions
runner installed on the VM (label `deti-vm`), since GitHub-hosted runners cannot reach the
university network. It runs:

```bash
docker compose -p coastline -f docker-compose.yml -f docker-compose.prod.yml -f docker-compose.observability.yml \
  --env-file ~/coastline/.env up -d --build --remove-orphans --wait
```

[`docker-compose.prod.yml`](docker-compose.prod.yml) serves the built web UI with nginx on port
`${FRONTEND_PORT:-80}` and proxies `/api` and Swagger UI to the backend; the database, RabbitMQ
and the backend are not published. Credentials live only in `~/coastline/.env` on the VM, including
`JWT_SECRET` (generate it once with `openssl rand -hex 32`) and the first admin's `ADMIN_EMAIL` and
`ADMIN_PASSWORD`.

### Observability dashboard (CL-24)

[`docker-compose.observability.yml`](docker-compose.observability.yml) adds Prometheus, Grafana and node-exporter to
the deployed stack. The dashboard is at `/grafana/`, behind the same nginx. The VM's `.env` needs
`GRAFANA_ADMIN_PASSWORD` (the deployment stops without it); `GRAFANA_PUBLIC_VIEW=true` shows the dashboard, read
only, without a login. To see it locally, set both in `.env` and run:

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml -f docker-compose.observability.yml up -d --build --wait
```

Then open http://localhost/grafana/. The dashboard and the alerts are files in [`observability/`](observability);
changes made in Grafana itself are not kept. The QA Manual ("Observability") explains the panels and the alerts.

### Staging

Every push to `Dev` that passes CI is deployed to the same VM by the `deploy-staging` job, as a second stack next to
production: project `coastline-staging`, web UI on port 8081 (`STAGING_PORT`). [`docker-compose.staging.yml`](docker-compose.staging.yml)
only changes the names and the port, so staging runs the production images with the same representative data, but
with its own database, broker and secrets. Nothing done there reaches production.

To promote what is on staging, check it there and merge the release pull request from `Dev` into `main`.
`/actuator/info` shows which commit each one runs.

The VM needs `~/coastline/.env.staging` once, with the same variables as `.env` but its own values. To start staging
again from an empty database (for example after a migration that was renumbered before its release):

```bash
docker compose -p coastline-staging down -v   # staging only; production is the project "coastline"
```

The next push to `Dev`, or re-running its last `deploy-staging` job, creates it again.


### Representative data (CL-21)

The deployed app also gets the synthetic, fictional data in
[`db/seed`](backend/src/main/resources/db/seed/R__seed_representative_data.sql): `docker-compose.prod.yml` adds
`classpath:db/seed` to `SPRING_FLYWAY_LOCATIONS`. Tests and the plain `docker compose up` keep only the small seed
of the versioned migrations (4 hubs, 10 vehicles).

| What | Seeded |
|---|---|
| Hubs and vehicles | 12 hubs (2 more in the beach zone) and 200 vehicles of the four types; the beach zone stays under its low-season cap |
| Accounts | 800 tourists and 7 staff accounts (`seed.*@example.test`); none can log in, as their password hash is not a BCrypt hash |
| History since 1 April 2026 | About 38,000 trips, each with the pass it used (all four products, priced by the season of the day) and some booked first; about 1,100 repairs with closed tickets on the BR14 SLA, some breached; the status history of every vehicle, so the KPIs have data |
| Today | A few vehicles in use, reserved, in maintenance (open tickets) or retired, with the matching trip, booking or ticket |

There are about 250 trips a day in high season and 50 in low season, more at the town festival. The script seeds
once: on a database that already has its hubs it does nothing, and a vehicle code registered by hand is skipped.
`RepresentativeDataIT` checks the counts, that the data agrees with the business rules and with itself, the KPIs
it gives, that it holds no credential and that running it again adds nothing. To get it locally, start the stack
with `docker-compose.prod.yml` as well.

### Accounts, access tokens and roles (US1.1, US1.2)

| Endpoint | What it does |
|---|---|
| `POST /api/auth/signup` | Creates a tourist account (`email`, `password` of 8–72 characters, `birthDate`). 409 if the email is registered, 400 if under 16 (BR1) |
| `POST /api/auth/login` | Returns a bearer access token valid for 1 hour. 401 for a wrong email or password |
| `GET /api/auth/me` | The logged-in account. Needs `Authorization: Bearer <token>` |

Tokens are signed with `JWT_SECRET` (at least 32 characters). Without it, the backend generates a random key at
startup, which is fine for development but logs everyone out on each restart.

Every account starts as a tourist. An admin assigns the other roles:

| Endpoint | Who | What it does |
|---|---|---|
| `PUT /api/vehicles/{code}/status` | Operator, admin | Changes a vehicle's state (US5.2) |
| `POST /api/hubs`, `POST /api/vehicles` | Operator, admin | Registers a hub or a vehicle (US5.1) |
| `GET /api/hubs` | Operator, admin, municipality manager | Lists the hubs with their capacity and zone |
| `GET /api/kpis?from=YYYY-MM-DD&to=YYYY-MM-DD&season=HIGH` | Municipality manager, admin | Business KPIs and technical metrics for the period (US8.1). `season` is optional (`CUSTOM` by default); 400 if the period ends before it starts or is longer than 366 days |
| `/api/seasons/**`, `/api/zones/**`, `PUT /api/rules` | Municipality manager, admin | The season calendar and the zone caps (US4.1), speed limits and the maximum trip duration (US4.2), see below |
| `GET /api/admin/users` | Admin | Lists accounts (email and role only) |
| `PUT /api/admin/users/{email}/role` | Admin | Body `{"role": "OPERATOR"}`. Assignable: `TOURIST`, `OPERATOR`, `TECHNICIAN`, `MUNICIPALITY_MANAGER`. 400 for `ADMIN`, 404 for an unknown email, 409 if the account is an admin |

Without a token these answer 401; with a token of another role, 403. Reading the fleet, signing up and logging in
need no token. The role travels inside the token, so a new role applies from the user's next login. In the web UI
an admin manages roles on the **Accounts** page, only operators and admins see the vehicle state controls and the
**Operations** page, and only municipality managers and admins see **KPIs & monitoring** and **Seasonal rules**. The fleet overview
stays public.

The first admin is created at startup from `ADMIN_EMAIL` and `ADMIN_PASSWORD` (at least 12 characters), only if
no account has that email yet; an existing account is never changed. Without both variables no admin is created.
Set them in your local `.env` (see [`.env.example`](.env.example)) to try the Accounts page, and never commit real
values.

### Vehicle rentals and trips (US3.2)

| Endpoint | Who | What it does |
|---|---|---|
| `GET /api/vehicles/available?hub=HUB-CENTRO&type=E_BIKE` | Public | Lists available vehicles, optionally filtered by hub and type |
| `POST /api/trips` | Tourist | Starts a trip immediately; body: `{"vehicleCode":"EB-001"}` |
| `GET /api/trips` | Tourist | Lists only the caller's trip history, newest first |
| `GET /api/trips/{id}` | Tourist | One of the caller's trips; 403 if it belongs to another tourist |
| `POST /api/trips/{id}/end` | Tourist | Ends the caller's active trip and locks the vehicle, only within 30 m of a hub (BR4) that has space and whose zone, if any, is under its cap for today's season (BR3). A full hub or zone answers 409 with `suggestedHub`, the nearest hub with space, and `fullZone` when it is the zone |
| `POST /api/bookings` | Tourist | Reserves a vehicle for a future interval |
| `GET /api/bookings` | Tourist | Lists only the caller's reservations, including expired and unlocked ones |
| `POST /api/bookings/{id}/unlock` | Tourist | Starts a trip from the caller's reservation during its unlock window |

Trip and booking endpoints require a tourist bearer token. A trip end moves a healthy vehicle to `AVAILABLE`;
low battery or a reported fault moves it to `MAINTENANCE`. The web UI shows a tourist's reservation and trip
history across reloads.

### Passes and payments (US2.1)

| Endpoint | Who | What it does |
|---|---|---|
| `GET /api/passes/offers` | Public | Today's season (BR8) and the price of each product, in euro cents |
| `POST /api/passes` | Tourist | Buys a product at today's price; body: `{"product":"DAY","paymentMethod":"pm_card_visa"}`. 402 if the card is declined, 502 if the payment provider is not available (nothing is charged) |
| `GET /api/passes` | Tourist | Lists the caller's passes with their state (`NOT_STARTED`, `ACTIVE`, `USED`, `EXPIRED`) |
| `GET /api/dashboard` | Tourist | The caller's dashboard (US3.4): active and past trips with duration and overtime cost (BR5), current pass, and every charge (pass; deposit per BR7, held, released or partly kept; overtime, charged or unpaid) with the total charged, in euro cents |

Products are a single trip and day, 3-day and 7-day passes. Every date has exactly one season, `LOW`, `MID`, `HIGH`
or `EVENT` (BR8); the prices per season are seeded by Flyway, and the season calendar is seeded too and then kept
by the municipality manager (see below). A pass starts at its first
unlock and lasts until 23:59 (Lisbon time) on its last day (BR6). Starting a trip or unlocking a reservation needs a
valid pass or an unused single trip, otherwise it answers 402; it uses the active pass first, then the oldest one not
started yet. In the web UI, **Passes and prices** is public; tourists buy there with a test card.

Payments go through a port with two adapters, chosen by `PAYMENT_PROVIDER`:

| `PAYMENT_PROVIDER` | What charges |
|---|---|
| `sandbox` (default) | An in-app test gateway, no key needed. `pm_card_chargeDeclined`, `pm_card_chargeDeclinedInsufficientFunds` and `pm_card_chargeDeclinedExpiredCard` are declined; any other token is approved |
| `stripe` | Stripe test mode. Needs `STRIPE_SECRET_KEY` set to a test key (`sk_test_...`); the backend refuses to start with any other key. `StripePaymentGatewayIT` runs against Stripe only when that variable is set |

Deposits and overtime (US2.2) use the same port and the card the pass was bought with:

- **Deposit (BR7):** the first unlock of a pass holds EUR 20 on its card (a Stripe PaymentIntent with manual capture).
  If the card refuses it, the unlock is refused (`402`). A job (`coastline.passes.deposit-settle-interval`, every
  minute) settles a deposit once its pass has ended, a single trip when its trip ends: it is released, or the unpaid
  overtime is taken from it and the rest released. Stripe lets an uncaptured hold lapse after about 7 days, so the
  deposit of a 7-day pass can lapse before the pass ends; the sandbox has no such limit.
- **Overtime (BR5):** charged when the trip ends, for every started minute past 120 minutes, or past the booking's end
  if that comes first, once the 5 minute grace period is over. A refused charge does not stop the trip from ending; it
  stays unpaid until the deposit is settled.

### Season calendar and zone caps (US4.1)

| Endpoint | Who | What it does |
|---|---|---|
| `GET /api/seasons/periods` | Municipality manager, admin | Lists the calendar's periods, earliest first |
| `POST /api/seasons/periods`, `PUT /api/seasons/periods/{id}` | Municipality manager, admin | Adds or changes a period; body: `{"season":"HIGH","startsOn":"2028-06-15","endsOn":"2028-09-15","name":"Summer 2028"}`. 409 if it shares a day with another period |
| `DELETE /api/seasons/periods/{id}` | Municipality manager, admin | Removes a period; its days become `LOW` |
| `GET /api/zones` | Municipality manager, admin | Each zone with its caps, today's season and cap, the vehicles parked in it now and its hubs |
| `POST /api/zones`, `PUT /api/zones/{code}` | Municipality manager, admin | Adds or changes a zone; body: `{"code":"MARINA","name":"Marina","caps":{"low":10,"mid":15,"high":20,"event":20}}` (no `code` on `PUT`). 409 for an existing code |
| `PUT /api/zones/{zone}/hubs/{hub}`, `DELETE ...` | Municipality manager, admin | Puts a hub into the zone (moving it from any other) or takes it out |
| `PUT /api/zones/{code}/speed-limit` | Municipality manager, admin | The zone's own speed limit, 5 to 25 km/h (BR12); body: `{"speedLimitKmh":15}`, or `null` to follow the limit for other roads (US4.2) |
| `GET /api/rules` | Public | The maximum trip duration (BR5), the speed limit for other roads and the limit that applies in each zone (BR12) |
| `PUT /api/rules` | Municipality manager, admin | Changes them; body: `{"maxTripDurationMinutes":120,"defaultSpeedLimitKmh":25}` (30 to 480 minutes, 5 to 25 km/h). A trip keeps the maximum in force when it ends, so a change applies to trips that end afterwards and never alters an overtime charge already made |

Periods cannot overlap, both of their days are included, and a day outside every period is `LOW`, so every date has
exactly one season (BR8); the database refuses an overlap too. Each zone has a vehicle cap for every season. A trip
cannot end at a hub of a zone that already holds today's cap (BR3); vehicles on a trip do not count, and lowering a
cap moves no vehicle. Flyway seeds scenario S4: the beach zone (hub Praia) takes 30 vehicles in low season and 60 in
high season, the old town (hub Centro) 25 all year. In the web UI this is the **Seasonal rules** page.

### Maintenance API

All maintenance endpoints require a bearer token. Operators and admins can list technicians and open tickets.
Technicians can list only their own tickets, ordered by SLA deadline, and close tickets assigned to them.

| Endpoint | Access | Purpose |
|---|---|---|
| `GET /api/maintenance/technicians` | Operator/admin | Lists technicians available for assignment |
| `POST /api/maintenance/tickets` | Operator/admin | Opens a ticket; SLA is 4 h in high season and 24 h otherwise |
| `GET /api/maintenance/tickets` | Technician | Lists assigned tickets, earliest deadline first |
| `PATCH /api/maintenance/tickets/{id}/complete` | Assigned technician | Closes an open ticket and records closure time and SLA breach |

Closing the final open ticket returns a vehicle in maintenance to available and clears its fault. A vehicle with
another open ticket remains in maintenance; a retired vehicle is never restored. Closing after the deadline sets
`slaBreached` to `true` in the response and stored ticket.

The public `GET /api/vehicles/available` returns only reservable vehicle identifiers, types and hub codes.
Full vehicle telemetry and fleet-state counts are restricted to operator/admin/technician roles.

See [CONTRIBUTING.md](CONTRIBUTING.md) for the workflow and [AGENTS.md](AGENTS.md) for AI agent instructions.
