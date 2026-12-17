---
title: "CoastLine: quality manual"
subtitle: "Teste e Qualidade de Software, Group 35, Iteration 5 (final)"
author:
  - "Daniel Duque (NMEC 124880)"
  - "Guilherme Martins (NMEC 125260)"
  - "Pedro Rocha (NMEC 125296)"
date: "v2026-12-17"
lang: en
toc: true
toc-depth: 2
numbersections: true
geometry: margin=2.4cm
fontsize: 10pt
colorlinks: true
---

# Practices compliance

One row per practice of the course guidelines. **Level:** E = expected, V = valued. Each row links to its evidence;
paths without a link are relative to the root of the [repository](https://github.com/DukDani/CoastLine-TQS-Project).

| ID | Practice | Level | Status | Evidence and notes |
|------|------------------------|-----|------------|-------------------------------------------------------------|
| PM1 | Scrum-like management in Jira | E | Done | Five sprints, one per iteration, with epics, stories and tasks in the [CL project](https://coastlinetqs.atlassian.net/jira/software/projects/CL/summary). Section 2.2 |
| PM2 | User stories with points and acceptance criteria | E | Partial | All 16 stories have acceptance criteria, for example [CL-41](https://coastlinetqs.atlassian.net/browse/CL-41). They were not estimated in points. Section 2.2 |
| PM3 | Jira linked to Git | E | Done | The key is in every branch, commit and pull request title, checked by [`pr-rules.yml`](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/pr-rules.yml). Development panel of any story |
| PM4 | Burndown and velocity | E | Partial | Without points, progress is measured in issues completed per sprint. Section 2.2 |
| PM5 | Requirements coverage in Xray | E | Done | Test plan [CL-93](https://coastlinetqs.atlassian.net/browse/CL-93), 105 Tests, results imported by CI. Section 2.3 |
| T1 | BDD: Gherkin scenarios automated with Cucumber | E | Done | [17 feature files](https://github.com/DukDani/CoastLine-TQS-Project/tree/main/backend/src/test/resources/features) with 105 scenarios. Section 5.4 |
| T2 | Unit tests for business logic | E | Done | `backend/src/test/java/**/*Test.java`. Section 5.2 |
| T3 | Integration tests, run separately | E | Done | `*IT.java` run by Failsafe in `./mvnw verify`, with Testcontainers; `./mvnw test` runs unit tests only. Section 5.2 |
| T4 | End-to-end tests of the web UI | E | Done | Playwright, [`e2e/tests`](https://github.com/DukDani/CoastLine-TQS-Project/tree/main/e2e/tests), [nightly run](https://github.com/DukDani/CoastLine-TQS-Project/actions/runs/49669675716). Section 5.3 |
| T5 | SLOs checked by a k6 load test | E | Done | `tests/k6/slo.js`, [nightly run](https://github.com/DukDani/CoastLine-TQS-Project/actions/runs/49669131649): all thresholds met. Section 5.5 |
| T6 | Test-driven development | V | Not adopted | Most stories commit their Gherkin scenarios before the code, but unit tests are not written first |
| T7 | Pairwise testing | V | Done | `EndTripPairwiseTest.java`, `docs/qa-manual/pairwise/check_end_trip_pairs.py`. Section 5.6 |
| T8 | Automated accessibility checks | V | Done | axe in Playwright, `e2e/tests/accessibility.spec.ts`. Section 3.5 |
| T9 | GBFS feed contract test | V | Not adopted | CoastLine publishes no GBFS feed |
| T10 | Further non-functional tests | V | Done | k6 stress and soak, `tests/k6/stress.js`, [results](https://github.com/DukDani/CoastLine-TQS-Project/blob/main/docs/qa-manual/results/k6-stress-soak-2026-12-10.md). Section 5.5 |
| Q1 | Static analysis and coverage dashboard | E | Done | SonarCloud with JaCoCo coverage: [backend](https://sonarcloud.io/project/overview?id=coastline-tqs_coastline-backend), [simulator](https://sonarcloud.io/project/overview?id=coastline-tqs_coastline-simulator). Section 3.3 |
| Q2 | Blocking quality gate on new code | E | Done | The gate fails the CI job, and GitHub requires that job to merge into `main`. Example: [failed run](https://github.com/DukDani/CoastLine-TQS-Project/actions/runs/49278844133), then [fixed](https://github.com/DukDani/CoastLine-TQS-Project/actions/runs/49280552327). Into `Dev` it is a team rule. Section 3.3 |
| Q3 | Dependency vulnerability scanning | E | Partial | Trivy scans the Java libraries packaged in the images and fails the build on a fixable CRITICAL one. Dependabot proposes updates weekly, but its alerts are off and npm packages are not scanned. Section 3.4 |
| Q4 | Peer code review | E | Done | Reviews with requested changes on [#40](https://github.com/DukDani/CoastLine-TQS-Project/pull/40), [#64](https://github.com/DukDani/CoastLine-TQS-Project/pull/64), [#65](https://github.com/DukDani/CoastLine-TQS-Project/pull/65). Section 3.2 |
| Q5 | Contributor guidelines | E | Done | [`CONTRIBUTING.md`](https://github.com/DukDani/CoastLine-TQS-Project/blob/main/CONTRIBUTING.md), pull request template. Section 3.1 |
| Q6 | Container image scanning or added security testing | V | Done | Trivy in the `docker` CI job, artifact `trivy-reports`. Section 3.4 |
| D1 | Feature branches, protected main, merge by pull request | E | Done | `main` requires a pull request, one approval and four green checks, also for admins. Section 4.1 |
| D2 | CI with quality gate, badge and failure notification | E | Done | [`ci.yml`](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/ci.yml), badge in the README, GitHub e-mails the author. Section 4.2 |
| D3 | Infrastructure as code | E | Done | `docker-compose.yml` and its `prod`, `staging` and `observability` overrides, Dockerfiles, Flyway migrations, workflows |
| D4 | Continuous delivery with representative data | E | Done | [Deployment of 10 December](https://github.com/DukDani/CoastLine-TQS-Project/actions/runs/48612310283); data in `backend/src/main/resources/db/seed`. Section 4.2 |
| D5 | Separate staging and production | V | Done | `docker-compose.staging.yml`, job `deploy-staging`, [#85](https://github.com/DukDani/CoastLine-TQS-Project/pull/85). Section 4.2 |
| D6 | Observability with SLO alerts | V | Done | Prometheus and Grafana, `observability/`, [#86](https://github.com/DukDani/CoastLine-TQS-Project/pull/86). Alerts show on the dashboard and are not sent by e-mail. Section 4.3 |
| AI1 | Team AI policy and declaration of AI use | E | Done | Sections 6.1 and 6.2; *AI usage* section of every pull request |
| AI2 | Versioned agent instructions | E | Done | [`AGENTS.md`](https://github.com/DukDani/CoastLine-TQS-Project/blob/main/AGENTS.md). Section 6.3 |
| AI3 | AI-assisted code review | E | Done | Findings posted on [#46](https://github.com/DukDani/CoastLine-TQS-Project/pull/46), [#64](https://github.com/DukDani/CoastLine-TQS-Project/pull/64), [#65](https://github.com/DukDani/CoastLine-TQS-Project/pull/65). Sections 3.2 and 6.6 |
| AI4 | Specification-driven generation (at least 2 stories) | E | Done | Five stories with their specification, pull request and corrections. Section 6.4 |
| AI5 | Critical analysis of AI's contribution | E | Done | Section 6.6 |
| AI6 | Coordination of several agents | V | Not adopted | Each member works with one agent on one story at a time |
| AI7 | Agents in the CI pipeline | V | Not adopted | No agent runs in CI |

# Project management

## Assigned roles

The team was formed with four members, but the fourth never joined. The three members all develop, and the QA duties
are shared.

| Role | Team member | Responsibilities for quality |
|------------------|------------------|----------------------------------------------------------|
| Team Coordinator | Daniel Duque | Keeps iterations on schedule; makes sure reviews happen and no QA duty is dropped |
| Product Owner | Guilherme Martins | Owns the backlog and the acceptance criteria; accepts stories |
| QA Engineer | Shared by the three | This manual, the test strategy, the Xray plan and the quality gate |
| DevOps Master | Pedro Rocha | CI, the container setup and the deployment |

## Backlog grooming and progress monitoring

The backlog lives in Jira (project key `CL`): 8 product epics, one epic for quality engineering and DevOps, 16 user
stories and the tasks that cut across stories. Each iteration is a sprint. The backlog is revised when a sprint
closes: unfinished stories move to the next one, and each story gets an owner.

**Work is distributed by user story.** The owner delivers the story end to end: endpoints, persistence, UI, Gherkin
scenarios and tests. Tasks are used only for work with no story, such as CI/CD, load tests and the reports. Generic
tasks that only grouped stories were closed in Iteration 3, because the Definition of Done already covers them.

1. A story is picked from the sprint and moved to *In Progress*.
2. The branch starts from `Dev` and carries the Jira key: `CL-43-see-available-vehicles`.
3. Every commit and the pull request title start with the key: `CL-43: add availability endpoint`.
4. Jira links branches, commits and pull requests to the issue through the key, so its Development panel shows the
   whole history.
5. After the merge, and once the Definition of Done (section 4.1) holds, the issue is moved to *Done*.

**Progress.** Issues completed in each sprint:

| Sprint | Dates | Issues completed | Of which stories |
|-------------|--------------------|------------------|-----------------------------|
| Iteration 1 | 8 to 19 November | 5 | 0 (concept and skeleton) |
| Iteration 2 | 20 to 27 November | 6 | 3, finished outside the sprint: CL-43, CL-50, CL-53 |
| Iteration 3 | 27 November to 3 December | 11 | 5 |
| Iteration 4 | 3 to 10 December | 15 | 6 |
| Iteration 5 | 10 to 17 December | In progress, 7 issues | 2: CL-42, CL-48 |

**What did not work.** Stories were not estimated in points, so there is no velocity in points, and a burndown can only
count issues, which vary a lot in size. Iteration 2 also left its three stories outside the sprint. We would estimate
from the first sprint if we started again.

## Requirements coverage

**How tests reach Xray.** Every Gherkin scenario is an Xray Test. The feature file carries the story key (`@CL-43`) and
each scenario carries its Test key (`@TEST_CL-59`) and, where it applies, the business rule (`@BR2`). The Tests are
linked to their stories in Jira, which gives the coverage per requirement. On every push to `main`, CI imports the
Cucumber results into a new Test Execution linked to the project's test plan
[CL-93](https://coastlinetqs.atlassian.net/browse/CL-93), for example
[CL-181](https://coastlinetqs.atlassian.net/browse/CL-181). Unit and integration results are kept as CI artifacts and
are not imported.

**Stories without tests.** None: each of the 16 stories has Gherkin scenarios. The matrix shows the coverage of the
business rules of the Product Specification (section 3.2). Boundary values are tested on both sides.

| Rule | Subject | Stories | Tests |
|------|----------------------|-----------|---------------------------------------------------------------------|
| BR1 | Minimum age 16 | US1.1 | Unit: the day before and the day of the 16th birthday, with a fixed clock. `tourist_signup_login.feature` |
| BR2 | Minimum battery 15 %, faults | US3.1, US3.2, US7.1 | Unit: 14 % and 15 %, vehicles in use. Integration over AMQP: low battery, fault. `vehicle_availability`, `fleet_overview` and `unlock_or_book_vehicle.feature` |
| BR3 | Hub capacity and zone cap | US3.3, US4.1 | Unit and pairwise. Integration: locks on the hub and zone. `end_trip_at_hub` and `zone_caps.feature`: 60th vehicle accepted, 61st refused, two tourists racing for the last space |
| BR4 | Trips end within 30 m of a hub | US3.3 | Unit; `end_trip_at_hub.feature` |
| BR5 | Maximum duration, overtime | US2.2, US3.4, US4.2 | Unit: 125 min free, 126 min costs €1.20, the end of a booking, a declined charge, the maximum in force at the end. `tourist_dashboard`, `deposit_and_overtime` and `speed_limits_and_max_duration.feature` |
| BR6 | Pass validity | US2.1 | Unit: start at the first unlock, 23:59:59 on the last day. `buy_pass.feature` |
| BR7 | Deposit hold | US2.2, US3.4 | Unit: first unlock only, declined hold, rollback, settlement. Stripe adapter against a mock server. `deposit_and_overtime.feature` |
| BR8 | One season per date | US2.1, US4.1 | Unit. Integration: the database refuses overlaps, inclusive boundaries. `season_calendar` and `buy_pass.feature` |
| BR9 | One active trip per tourist | US3.2 | Unit. Integration: the database refuses a second active trip. `unlock_or_book_vehicle.feature` |
| BR10 | No overlapping bookings | US3.2 | Unit. Integration: overlap found, back-to-back allowed. `unlock_or_book_vehicle.feature` |
| BR11 | Unstarted bookings expire | US3.2 | Unit. Integration: the query for due bookings. `unlock_or_book_vehicle.feature` |
| BR12 | Speed limit per zone | US4.2 | Unit: 4 and 26 km/h refused, default limit. Integration: seeded limits and database checks. `speed_limits_and_max_duration.feature` |
| BR13 | Valid lifecycle transitions | US5.2, US6.2 | Unit; `vehicle_lifecycle` and `maintenance_ticket_completion.feature` |
| BR14 | SLA deadline by season | US6.1, US6.2 | Unit: season boundaries, 4 h and 24 h, breach on late closure. `maintenance_tickets` and `maintenance_ticket_completion.feature` |

# Code quality management

## Guidelines for contributors

[`CONTRIBUTING.md`](https://github.com/DukDani/CoastLine-TQS-Project/blob/main/CONTRIBUTING.md) has the workflow, the
review checklist and the references we follow. [`AGENTS.md`](https://github.com/DukDani/CoastLine-TQS-Project/blob/main/AGENTS.md)
has the full rules, shared by people and AI agents. The key choices are:

- **Java.** Spring Boot conventions, four-space indent, constructor injection, records for DTOs, no wildcard imports. One
  package per business module, with adapters under `*.adapter.*`.
- **TypeScript.** Strict mode, functional components, and API calls only through `src/api/*`.
- **API.** Thin controllers that return DTOs, never JPA entities.
- **Database.** Schema changes only through new Flyway migrations. An applied migration is never edited.
- **Tests.** New logic comes with unit tests, new adapters and persistence with integration tests, and stories with
  Gherkin scenarios. A bug fix includes a test that fails before the fix.
- **Data.** Only synthetic data. No secrets or personal data in the repository, in prompts or in logs.


## Code review

Every change goes through a pull request and is approved by a member who did not write it. The `PR rules` workflow
checks the branch name, the title, the commits, the completed template and the reviewer. The reviewer's checklist:

- the change does what the acceptance criteria say, and nothing unrelated;
- new logic has unit tests, and new adapters and persistence have integration tests;
- the tests would fail if the code were wrong;
- there are no secrets, credentials or personal data;
- errors are handled, and inputs are validated at the API boundary;
- names are clear, with no dead code;
- the author understands the AI-generated parts and can explain them;
- AI review findings are recorded as accepted or rejected.

**AI-assisted review.** The reviewer may ask an AI assistant (Claude Code) to read the pull request against the story's
acceptance criteria and report only blocking problems. The reviewer checks each finding in the code, decides whether it
is valid, and posts the accepted ones as review comments under their own name. The assistant does not post, approve or
merge. Findings and their outcome are in section 6.6.

The first AI review looked at the Iteration 1 baseline:

| ID | Finding | Outcome |
|----|-----------------------------------------------|-------------------------------------------------|
| F1 | The specification said a vehicle below the minimum battery stays available, but the code moves it to maintenance | Accepted. The specification was corrected (Product Specification, 3.3) |
| F2 | Cucumber scenarios shared data, so results depended on their order | Accepted. Each step class now removes the data its scenarios create |
| F3 | A global handler turns every `IllegalArgumentException` into HTTP 400, which can hide a programming error | Open. Newer modules use their own exception types; the KPI period check still relies on the handler |

## Static analysis and quality gates

- **SonarCloud** analyses the backend and the simulator on every pull request and on `main`, with the coverage measured
  by JaCoCo over unit and integration tests. The dashboards (linked in section 1, Q1) are private to the team's
  organization, so we show them at the presentation.
- **Frontend.** `oxlint` and the TypeScript compiler run in CI, and any error fails the job.

**Quality gate.** The default "Sonar way" gate, applied to new code:

| Condition on new code | Why this threshold |
|-----------------------------|------------------------------------------------------------------|
| Coverage at least 80 % | Matches the Definition of Done, which asks for tests of new logic, and leaves room for configuration and wiring |
| Duplicated lines at most 3 % | Keeps copied code out of the modules |
| Reliability and security rating A | No new bug or vulnerability reaches `main` |
| Maintainability rating A | Keeps the technical debt of new code low |
| All security hotspots reviewed | A person looks at each security-sensitive line |

**How it blocks.** CI waits for the gate (`-Dsonar.qualitygate.wait=true`), so a failed gate fails the `backend` or
`simulator` job. Both jobs are required checks on `main`, which applies to admins too. `Dev` has no branch protection:
there, not merging a red pull request is a team rule. The record supports it: the `Main guard` workflow inspects every
merge afterwards, and it never found one with a failed build, test or gate.

**Evidence.** The gate failed on four pieces of work, which were then fixed: sign-up (CL-39), KPIs (CL-54), passes (CL-41)
and deposits (CL-42). In CL-39 a new random generator was created for each key, fixed in
[#44](https://github.com/DukDani/CoastLine-TQS-Project/pull/44).

**Limits.** SonarCloud's free plan analyses only `main` and pull requests, so pushes to `Dev` are built and tested
without it. Findings are fixed, not suppressed: `// NOSONAR` or an excluded file needs a Jira issue that explains why.

## Security

- **Code.** SonarCloud's security rules and hotspots are part of the gate. The reviewer looks at them before approving.
- **Container images and Java libraries.** The `docker` CI job scans the backend, simulator and frontend images with
  Trivy, including the libraries packaged inside them. A CRITICAL vulnerability that has a fix fails the build. HIGH
  ones are listed in the `trivy-reports` artifact and fixed in their own pull request. CL-24 brought the images to no
  fixable HIGH or CRITICAL findings.
- **Dependencies.** Dependabot opens weekly update pull requests for Maven, npm, Docker and GitHub Actions. **This
  practice is incomplete:** Dependabot's vulnerability alerts are not enabled, npm packages are not scanned, and
  none of its 41 pull requests was merged (25 are open). Some failed CI, such as the jump to Spring Boot 4.2. Security fixes came from Trivy's findings instead.
- **Secrets.** Never committed. On the VM they live in one environment file per environment. Without `JWT_SECRET` the
  backend generates a random key at startup. The backend refuses any Stripe key that is not a test key.
- **Authentication.** Passwords are stored only as BCrypt hashes. Login returns a token valid for one hour. A wrong
  password and an unknown email give the same answer, so the API does not reveal which emails are registered.
- **Access control.** The rules live in one class, `SecurityConfig`. The web UI hides what a role cannot use, but the
  backend enforces it. Protected endpoints have tests for 401 without a token and 403 with another role, and
  `user_roles.feature` checks the rules end to end.
- **Open item.** There was no threat analysis or penetration test.

## Accessibility

axe checks the guest pages and the tourist's pages against WCAG 2.1 levels A and AA, inside the Playwright suite
(`accessibility.spec.ts`). Any violation fails the run. The first run found colour contrast failures, which CL-24 fixed.
The operator, technician and municipality pages are not covered, and automated checks find only part of the problems: no
one tested the product with a screen reader.

# Continuous delivery pipeline (CI/CD) and observability

## Development workflow

### Coding workflow {-}

We use feature branches with an integration branch, `Dev`, as the teacher asked:

1. Create `CL-<n>-short-description` from `Dev`.
2. For a story, commit the Gherkin scenarios first, then the code and its tests. An AI assistant may write them under
   `AGENTS.md`; the author reads and tests the result before pushing.
3. Open a pull request into `Dev` and complete the template, including the Definition of Done and the AI usage section.
4. Fix what CI and the reviewer find. After the approval, squash-merge and delete the branch. `Dev` is deployed to
   staging.
5. At the end of the iteration, a release pull request takes `Dev` into `main`, which is deployed to production.

**Protection of `main`:** a pull request with one approval and green `backend`, `simulator`, `frontend` and `docker
images` checks, also for admins, with no force pushes. `Dev` has the same rules by team agreement, without GitHub's
protection.

**When the rules were broken.** On 2 December, five commits of CL-39 were pushed straight to `main`. They were reverted
in [#41](https://github.com/DukDani/CoastLine-TQS-Project/pull/41) and delivered again through
[#42](https://github.com/DukDani/CoastLine-TQS-Project/pull/42). The `Main guard` workflow detected it, and still flags
merges: mostly pull requests merged while `pr-conventions` (title, template, reviewer) was red, and six without an
independent approval.

### Definition of Done {-}

A story is done when:

1. its acceptance criteria are covered by Gherkin scenarios that pass;
2. new business logic has unit tests, and new adapters and persistence have integration tests;
3. `./mvnw verify` and `npm run build` pass, and CI is green;
4. the SonarCloud quality gate passes on new code;
5. the pull request follows the template, including the AI usage section;
6. a member other than the author has reviewed and approved it;
7. the README, the API documentation and this manual are updated when behaviour changes.

## CI/CD pipeline and tools

[`ci.yml`](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/ci.yml) runs on every push to `main` or
`Dev` and on every pull request into them.

| Job | What it does |
|-----------------|--------------------------------------------------------------------------------|
| `backend` | `./mvnw verify`: unit, integration and Cucumber tests, and coverage. Then the SonarCloud analysis and gate. On `main`, imports the Cucumber results into Xray |
| `simulator` | The same for the fleet simulator |
| `frontend` | `npm ci`, lint, type check and build |
| `docker` | After the three above: builds every image and scans them with Trivy. Building the Prometheus image also tests the alert rules |
| `deploy-staging` | On pushes to `Dev`: deploys to staging and runs the smoke test |
| `deploy` | On pushes to `main`: deploys to production and runs the smoke test |

Other workflows: [`e2e.yml`](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/e2e.yml) and
[`performance.yml`](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/performance.yml) run every night,
on demand and on pull requests that change those tests. `pr-rules.yml` and `main-guard.yml` check the team's rules.

**Failures.** GitHub e-mails the author of the run and shows the failed step on the pull request. The README has the
badge of `main`.

**Deployment.** Both environments run on the department VM `deti-tqs-17.ua.pt`, deployed by a self-hosted runner, since
GitHub's runners cannot reach the university network.

| | Staging | Production |
|------------------|-------------------------------------|-------------------------------------|
| Deployed from | `Dev` | `main` |
| Address | `http://deti-tqs-17.ua.pt:8081` | `http://deti-tqs-17.ua.pt` |
| Compose project | `coastline-staging` | `coastline` |
| Data | representative; can be reset | representative; kept |
| Secrets on the VM | `~/coastline/.env.staging` | `~/coastline/.env` |

They share no container, network or volume, so a broken migration on staging does not touch production. They do share the
machine, so load tests run on disposable stacks in CI instead. A deployment succeeds only when every container is
healthy, the API answers through nginx, and `/actuator/info` names the commit just built. **Promotion** is the release
pull request: the team checks the release on staging, then merges `Dev` into `main`.

**Representative data.** 12 hubs, 200 vehicles, 800 tourists, 7 staff accounts and about 38,000 trips since 1 April 2026,
busier in high season. All of it is synthetic, and no seeded account can log in. `RepresentativeDataIT` checks that the
data follows the business rules.

## System observability

**Dashboard.** In production, Prometheus collects metrics every 15 seconds and keeps them for 15 days. Grafana shows them
at `http://deti-tqs-17.ua.pt/grafana/`, open for reading; editing needs the administrator's password.

| Row | What it answers |
|----------------------|---------------------------------------------------------------------------|
| SLOs and alerts | Are the SLOs met now, and which alerts are active? |
| Events and flow | Do readings flow from the simulator to the vehicles, or do they wait? What did tourists do (sign-ups, passes, bookings, unlocks, trips)? |
| Exceptions | Which exceptions were not handled in the last 24 hours, and where? How many 4xx and 5xx answers and warnings? |
| Infrastructure | Are all services up? CPU, memory and disk of the VM, heap, database connections, API latency |

**Alerts.** They are listed on the dashboard and are not sent by e-mail or chat, so someone has to look.

| Alert | Condition | SLO |
|----------------------------|------------------------------------------------------------|------|
| `BookingLatencyAboveSlo` | Booking p95 above 500 ms for 5 minutes | SLO1 |
| `TelemetryLagAboveSlo` | Telemetry lag p95 above 5 s for 5 minutes | SLO2 |
| `TelemetryStopped` | No reading for 5 minutes, checked for 5 more | SLO2 |
| `BookingErrorRateAboveSlo` | More than 1 % of bookings answered 5xx for 5 minutes | SLO3 |
| `UnhandledErrors` | Any 5xx answer in the last 10 minutes | |
| `ServiceDown` | A monitored service does not answer for 2 minutes | |
| `DiskAlmostFull` | A disk is more than 90 % full for 10 minutes | |

The rules are in `observability/prometheus/slo-rules.yml`, with unit tests in `slo-rules.test.yml` that run in CI.

**Health.** Docker Compose checks every application container. The backend is healthy only while the database and the
broker answer. `/actuator/health` and `/actuator/info` (with the deployed commit) are public; `/actuator/prometheus` is
reachable only inside the VM, and `ObservabilityIT` checks that the backend exposes no other actuator endpoint.

**Logs.** Each container's log is kept on the VM, rotated at five files of 10 MB. They hold no secrets, tokens or
personal data: the nginx access log leaves out the client's address and the query string. When a deployment fails, the
job prints the last 200 lines of every service.

**KPI page.** The municipality sees booking latency, error rate and telemetry lag next to the business KPIs (US8.1).

## Artifacts repository

Not adopted. Images are built on the VM from the commit being deployed, so there is no registry. CI keeps test reports,
coverage, scan reports and k6 summaries as workflow artifacts.

# Continuous testing

## Overall testing strategy and test development practice

We follow the test pyramid: many unit tests, fewer integration and acceptance tests, and a few end-to-end tests. For
stories we use BDD: the scenarios are written from the acceptance criteria, and mostly committed before the code.

| Level | Tools | Runs |
|--------------------|---------------------------------------------|--------------------------------------------|
| Unit, web slice | JUnit 5, Mockito, AssertJ, MockMvc | Every pull request and push to `Dev` or `main` |
| Integration | Testcontainers (PostgreSQL, RabbitMQ), Awaitility | Same |
| Acceptance | Cucumber over the REST API | Same; results to Xray from `main` |
| Smoke | `curl` in the deploy jobs | Every deployment |
| End to end, accessibility | Playwright, axe | Every night, on demand, and on changes to `e2e/` |
| Performance | k6 | SLOs every night; stress and soak on demand |

The last full backend run of Iteration 5 (14 December, CL-42) had 524 unit tests and 256 integration and acceptance tests,
with no failures and 4 skipped because they need a Stripe key. A failing test fails the job, so it blocks the merge and
the deployment.

**Principles**

- **Boundary values.** Each rule is tested just inside and just outside its limit.
- **Isolation.** A scenario creates its own data and removes it.
- **Determinism.** Business time comes from an injected clock. Tests wait with Awaitility instead of sleeping.
- **No weakened tests.** A test is never disabled or deleted to make a build pass. `@Disabled` needs a Jira issue.

## Developer-facing tests (unit, integration, API)

**Unit tests** (`*Test.java`) are required for any new business logic, with collaborators mocked. They need no Docker and
run with `./mvnw test`. The most relevant ones cover the rules where a mistake costs money or blocks a rider:
`OvertimePolicyTest`, `HubParkingServiceTest`, `TelemetryServiceTest`, `TripServiceTest` and `SeasonCalendarTest`.

**API tests** (`*ControllerTest.java`) load one controller with the application's real security rules, and check
validation, error answers and access by role.

**Integration tests** (`*IT.java`) are required for new adapters and persistence. Failsafe runs them in `./mvnw verify`,
apart from the unit tests. They use a real PostgreSQL and RabbitMQ.

| What | How |
|----------------------|---------------------------------------------------------------------------|
| Persistence | Real migrations on PostgreSQL, including the constraints that enforce BR8 and BR9 |
| Fleet simulator | `TelemetryAmqpIT` publishes messages of the contract to a real broker and waits for the vehicle to change. The simulator has its own tests |
| Payment provider | The Stripe adapter runs against a mock server in CI. `StripePaymentGatewayIT` calls Stripe's test mode only where a key is set, so CI skips it |
| API documentation | `OpenApiDocumentIT` fails if an operation has no summary, description or tag |

## End-to-end tests

Playwright drives Chromium against the whole stack, started like production.

| Journey | Stories | Spec |
|-----------------------------------------------|-----------------|------------------------------|
| Sign up, log in and out, wrong password, duplicate email, under 16, expired token | US1.1 | `tourist-account.spec.ts` |
| Compare prices, buy a pass, declined card | US2.1 | `buy-pass.spec.ts` |
| Find a vehicle, ride it and end the trip at its hub; book one for later | US3.1 to US3.3 | `ride.spec.ts` |
| An admin makes an operator, who registers a hub and a vehicle and sees the fleet | US1.2, US5.1 | `operator-fleet.spec.ts` |

Each test creates its own accounts and codes, so tests run in parallel. The technician's and the municipality's pages have
no end-to-end test; Cucumber covers their rules through the API.

## Acceptance testing and BDD

Every story needs Gherkin scenarios for its acceptance criteria. The story's owner writes them, usually as the first
commit of the branch, so the pull request shows the specification before the code. Cucumber runs them against the REST
API of the whole backend, on real infrastructure. They do not use the browser, which keeps them fast enough for every
pull request; Playwright covers the web UI separately.

Each new scenario gets its Xray Test before the merge, and its key goes into the tag `@TEST_CL-n`. Section 2.3 explains
how results reach Xray.

## Non-functional testing

**SLOs (T5).** `tests/k6/slo.js` runs every night on a disposable stack. Fifty virtual tourists search and book at the
same time while the simulator publishes 10 readings per second.

| SLO | Threshold | Nightly run of 15 December |
|--------------------------|-----------------------------------|--------------------------|
| SLO1, booking latency | p95 below 500 ms | 160 ms |
| SLO2, telemetry lag | p95 below 5 s, at 9.5 readings/s or more | 0.17 s, at 10.28 readings/s |
| SLO3, booking errors | 5xx below 1 % | 0 of 50 |

All 15 runs of this workflow passed. A run makes only 50 bookings, so it checks a short peak and not sustained load, which
is why we added the next two tests.

**Stress and soak (T10).** `tests/k6/stress.js` runs on demand. The results of 10 December, on one laptop:

| Test | Load | Booking p95 | Result |
|---------|--------------------------------|----------------|---------------------------------------|
| Stress | Up to 200 booking flows/s | 5 to 6 ms | Passed |
| Stress | Up to 400/s | 5 to 6 ms | Passed |
| Stress | Up to 1000/s, to find the limit | 53 ms at the peak | Saturated near 500/s; no request failed |
| Soak | 5/s for 10 minutes | 7 ms at the end | Passed; memory unchanged |

The laptop also ran k6, so the limit belongs to the whole setup. Accessibility is in section 3.5. The full results are in
`docs/qa-manual/results/`.

## Other test techniques

**Pairwise testing (T7).** Ending a trip depends on five parameters with 256 combinations. `EndTripPairwiseTest` covers
every pair of values in 16 rows, each with its expected outcome. It addresses the risk of an interaction between hub
capacity, zone cap and season that the individual tests miss. `check_end_trip_pairs.py` proves that no pair is missing.

**Tests of the alert rules.** `promtool` runs the alert rules against synthetic series, so a wrong alert fails CI.

## Exploratory testing

There were no planned sessions with charters. Some pull requests record manual checks of the story on the running stack,
for example [#42](https://github.com/DukDani/CoastLine-TQS-Project/pull/42), [#69](https://github.com/DukDani/CoastLine-TQS-Project/pull/69) and [#72](https://github.com/DukDani/CoastLine-TQS-Project/pull/72). This is a gap: most problems were found by reading code in review, and structured sessions on the web UI would
probably have found others.

# AI and agents in quality engineering

## Team policy for the use of AI

AI assistants may be used for code, tests, documentation and review, under these rules:

1. **People stay accountable.** The author understands what was generated and can explain it. Code that nobody on the team
   can explain is not merged.
2. **A person approves every pull request.** Agents never merge and never push to `main` or `Dev`.
3. **No secrets or personal data** in prompts, code, logs or test data.
4. **Specification first.** For generated stories, the acceptance criteria and Gherkin scenarios are the input.
5. **No weakened gates.** An agent does not disable linters, tests or gates.
6. **Transparency.** Every pull request declares the tool, its scope and the review findings.

Advice to a newcomer: give the agent one story at a time, with its acceptance criteria and boundaries; run the result on
the real stack; and ask what happens with two users at once, with another role and with past data, because our generated code missed
those cases.

## Declaration of AI use

| Tool | Used for | How the output was verified |
|--------------------------|----------------------------------------------|---------------------------------------|
| Claude Code (Daniel, Guilherme) | Code, tests, Gherkin scenarios, CI workflows and documentation of most stories and tasks; the final version of both reports | Author's reading, test suite, quality gate, peer review |
| Claude Code (Daniel) | Review of pull requests and of the Iteration 1 baseline | The reviewer checked each finding in the code before posting it |
| Claude (Pedro) | Bug fixes and help with the web UI (CL-51), review of the pull request rules (CL-75) | Author's reading, test suite, peer review |
| ChatGPT (Pedro) | Bug fixes and help with features (CL-51) | Author's reading, test suite, peer review |
| Assistant not named in the pull request (Pedro) | Bug fixes, code review and documentation (CL-22, CL-52, CL-54) | Author's reading, test suite, peer review |
| GitHub Copilot review | Asked once, on [#63](https://github.com/DukDani/CoastLine-TQS-Project/pull/63); it could not read the files | No output used |

The scope of each use is in the *AI usage* section of its pull request.

## Agent instructions and coordination

[`AGENTS.md`](https://github.com/DukDani/CoastLine-TQS-Project/blob/main/AGENTS.md) is the single set of instructions for
AI agents. It covers the repository layout, build and test commands, architecture rules, code style, test rules, the
Definition of Done and the hard rules (never merge, never push to `main` or `Dev`, no secrets, no disabled tests). The
whole team maintains it. If it disagrees with this manual, the manual wins and the file is corrected in the same pull
request.

Several agents were not coordinated. Each member works with one assistant on one story; the handoff between members is the
pull request, which is also the human checkpoint.

## Specification-driven generation

In these stories the Gherkin scenarios were committed first, and Claude Code generated the implementation from them. Daniel
reviewed all five; for #25 the review shows only in the follow-up commits, not on GitHub.

| Story | Specification | PR | What had to be corrected, and why |
|------------------|-------------------------------------|-----|-----------------------------------------|
| US5.2 vehicle lifecycle (CL-50) | `vehicle_lifecycle.feature` | [#25](https://github.com/DukDani/CoastLine-TQS-Project/pull/25) | Operators could make the transitions that belong to bookings and trips. The scenarios did not say who may cause each one |
| US5.1 hubs and vehicles (CL-49) | `hub_vehicle_registration.feature` | [#40](https://github.com/DukDani/CoastLine-TQS-Project/pull/40) | Two simultaneous registrations with the same code gave a 500 instead of a 409 |
| US3.2 unlock and book (CL-44) | `unlock_or_book_vehicle.feature` | [#46](https://github.com/DukDani/CoastLine-TQS-Project/pull/46) | Unlocking a booking did not check the battery again (BR2). A scenario was added, then the fix |
| US3.3 end of trip (CL-45) | `end_trip_at_hub.feature` | [#64](https://github.com/DukDani/CoastLine-TQS-Project/pull/64) | The tests passed, but simulated vehicles were never near a hub, so no real trip could end. The UI also hid the suggested hub |
| US4.2 speed limits (CL-48) | `speed_limits_and_max_duration.feature` | [#81](https://github.com/DukDani/CoastLine-TQS-Project/pull/81) | Changing the maximum duration changed the overtime of past trips. A scenario was added, then the fix |

US1.1, US1.2, US2.2, US3.1 and US3.4 followed the same order, with scenarios first.

## Agents in the CI pipeline

Not adopted. No agent runs in CI, and no agent has credentials to merge or deploy.

## Critical analysis of AI's contribution

The figures come from the *AI usage* section of the pull requests, their reviews and the CI history, up to 16 December.
They cover the 42 pull requests of the team that were delivered, without Dependabot's.

**How much was produced by AI**

| Pull requests | Number | Share |
|-----------------------------------------------------------|-------:|------:|
| Produced mostly by AI, then read and tested by the author | 30 | 71 % |
| AI helped with part of it (fixes, review, documentation) | 6 | 14 % |
| AI declared, but the scope was left blank | 2 | 5 % |
| No AI, or not declared (the template did not exist yet) | 4 | 10 % |

Evidence, by row: mostly AI [#23](https://github.com/DukDani/CoastLine-TQS-Project/pull/23), [#24](https://github.com/DukDani/CoastLine-TQS-Project/pull/24), [#25](https://github.com/DukDani/CoastLine-TQS-Project/pull/25), [#35](https://github.com/DukDani/CoastLine-TQS-Project/pull/35), [#37](https://github.com/DukDani/CoastLine-TQS-Project/pull/37), [#40](https://github.com/DukDani/CoastLine-TQS-Project/pull/40), [#41](https://github.com/DukDani/CoastLine-TQS-Project/pull/41), [#42](https://github.com/DukDani/CoastLine-TQS-Project/pull/42), [#43](https://github.com/DukDani/CoastLine-TQS-Project/pull/43), [#45](https://github.com/DukDani/CoastLine-TQS-Project/pull/45), [#46](https://github.com/DukDani/CoastLine-TQS-Project/pull/46), [#60](https://github.com/DukDani/CoastLine-TQS-Project/pull/60), [#61](https://github.com/DukDani/CoastLine-TQS-Project/pull/61), [#64](https://github.com/DukDani/CoastLine-TQS-Project/pull/64), [#66](https://github.com/DukDani/CoastLine-TQS-Project/pull/66), [#68](https://github.com/DukDani/CoastLine-TQS-Project/pull/68), [#69](https://github.com/DukDani/CoastLine-TQS-Project/pull/69), [#72](https://github.com/DukDani/CoastLine-TQS-Project/pull/72), [#73](https://github.com/DukDani/CoastLine-TQS-Project/pull/73), [#74](https://github.com/DukDani/CoastLine-TQS-Project/pull/74), [#75](https://github.com/DukDani/CoastLine-TQS-Project/pull/75), [#76](https://github.com/DukDani/CoastLine-TQS-Project/pull/76), [#77](https://github.com/DukDani/CoastLine-TQS-Project/pull/77), [#78](https://github.com/DukDani/CoastLine-TQS-Project/pull/78), [#80](https://github.com/DukDani/CoastLine-TQS-Project/pull/80), [#81](https://github.com/DukDani/CoastLine-TQS-Project/pull/81), [#82](https://github.com/DukDani/CoastLine-TQS-Project/pull/82), [#85](https://github.com/DukDani/CoastLine-TQS-Project/pull/85), [#86](https://github.com/DukDani/CoastLine-TQS-Project/pull/86), [#87](https://github.com/DukDani/CoastLine-TQS-Project/pull/87); part [#34](https://github.com/DukDani/CoastLine-TQS-Project/pull/34), [#39](https://github.com/DukDani/CoastLine-TQS-Project/pull/39), [#47](https://github.com/DukDani/CoastLine-TQS-Project/pull/47), [#67](https://github.com/DukDani/CoastLine-TQS-Project/pull/67), [#70](https://github.com/DukDani/CoastLine-TQS-Project/pull/70), [#71](https://github.com/DukDani/CoastLine-TQS-Project/pull/71); scope blank [#38](https://github.com/DukDani/CoastLine-TQS-Project/pull/38), [#44](https://github.com/DukDani/CoastLine-TQS-Project/pull/44); none or not declared [#2](https://github.com/DukDani/CoastLine-TQS-Project/pull/2), [#3](https://github.com/DukDani/CoastLine-TQS-Project/pull/3), [#36](https://github.com/DukDani/CoastLine-TQS-Project/pull/36), [#63](https://github.com/DukDani/CoastLine-TQS-Project/pull/63).
The release pull request [#79](https://github.com/DukDani/CoastLine-TQS-Project/pull/79) only merges `Dev` into `main` and is not counted.

Three of the 30 ([#23](https://github.com/DukDani/CoastLine-TQS-Project/pull/23), [#24](https://github.com/DukDani/CoastLine-TQS-Project/pull/24), [#25](https://github.com/DukDani/CoastLine-TQS-Project/pull/25)) predate the template, and their commits name the assistant. In another ([#37](https://github.com/DukDani/CoastLine-TQS-Project/pull/37)), the
*No AI used* box was ticked but the text describes the assistant's work. Declaring honestly needs a reviewer who reads that section.

**Findings of AI-assisted reviews**

| Pull request | Blocking findings | Outcome |
|--------------------|------------------------------------------------------|---------------------------------|
| [#40](https://github.com/DukDani/CoastLine-TQS-Project/pull/40) (US5.1) | Two registrations with the same code at once gave a 500 instead of a 409 (check first, insert after) | Fixed in the same pull request |
| [#46](https://github.com/DukDani/CoastLine-TQS-Project/pull/46) (US3.2) | Battery not checked when unlocking a booking | Fixed in the same pull request |
| [#47](https://github.com/DukDani/CoastLine-TQS-Project/pull/47) (US8.1) | Utilization always 0 %, the public fleet page behind login, an untested access rule, a test that failed around midnight | Fixed in [#60](https://github.com/DukDani/CoastLine-TQS-Project/pull/60) |
| [#64](https://github.com/DukDani/CoastLine-TQS-Project/pull/64) (US3.3) | Simulated vehicles away from hubs, hidden suggestion, missing Test keys | Fixed in the same pull request |
| [#65](https://github.com/DukDani/CoastLine-TQS-Project/pull/65) (US6.1) | Wrong Xray tags, fault not cleared, broken end-to-end tests, only one season tested; too many changes together | Closed and delivered again as [#67](https://github.com/DukDani/CoastLine-TQS-Project/pull/67) and [#70](https://github.com/DukDani/CoastLine-TQS-Project/pull/70) |
| [#81](https://github.com/DukDani/CoastLine-TQS-Project/pull/81) (US4.2) | Overtime of past trips changed with the setting, among three | Fixed in the same pull request |

All these findings led to changes and none was recorded as rejected. We
read that number with care: the reviewer decides what to post, and findings dropped before that are not recorded. Several pull requests still say "none yet" in the findings
field, which nobody updated after the review.

**Rework and failures traced to AI output**

- All five stories of section 6.4 needed corrections in review. The causes: missing concurrency, a rule
  checked on one path but not on the other, behaviour that only fails on the running system, and past data changed by a
  new setting.
- The quality gate failed on four pieces of work (section 3.3), three of them mostly written by AI: sign-up (CL-39,
  fixed in [#44](https://github.com/DukDani/CoastLine-TQS-Project/pull/44)), passes (CL-41, [#69](https://github.com/DukDani/CoastLine-TQS-Project/pull/69)) and deposits (CL-42, [#82](https://github.com/DukDani/CoastLine-TQS-Project/pull/82)). The fourth, KPIs (CL-54, [#47](https://github.com/DukDani/CoastLine-TQS-Project/pull/47)), was written by
  a person with AI help on fixes.
- Generated code reached CI without having been compiled. The agent's environment had no JDK 21, so CI was the first
  build: a test assertion in CL-45 ([#64](https://github.com/DukDani/CoastLine-TQS-Project/pull/64)) and a duplicated test method in CL-46 ([#73](https://github.com/DukDani/CoastLine-TQS-Project/pull/73)) did not compile.
- Generated integration tests failed in CI for CL-46 (endpoints without a Swagger description, once `Dev` brought in that
  check) and CL-48 (a change not yet written to the database when the test read it).
- An agent changed things outside its story. In CL-45 it edited `ci.yml` to get around a SonarCloud failure that
  [#61](https://github.com/DukDani/CoastLine-TQS-Project/pull/61) had already fixed on `main`, and the reviewer asked for the change to be removed. Its commits also stored some
  files with Windows line endings, so whole files showed as changed in review until they were converted back.
- The generated sign-up and login commits (CL-39) reached `main` by a direct push, without review, because the git hooks
  were not enabled in that clone. CI failed on `main`, so nothing was deployed; [#41](https://github.com/DukDani/CoastLine-TQS-Project/pull/41) reverted them and [#42](https://github.com/DukDani/CoastLine-TQS-Project/pull/42) brought
  them back through review.
- A feature written with the `Rule:` keyword ran in Cucumber but could not be imported into Xray, and had to be split in
  [#80](https://github.com/DukDani/CoastLine-TQS-Project/pull/80).

**Where AI helped.** It was fast at work with a clear specification: endpoints, migrations, access rules, boundary tests and
CI configuration. With it, three people delivered the 16 stories in under six weeks with tests at every level. As a reviewer it
was good at reading a whole change against the acceptance criteria.

**Where it failed.** Generated tests repeat the assumptions of the generated code. In US3.3 every test was green and the
feature was unusable on the real system. A green build therefore says less when the same tool wrote both sides, and the
useful checks were the independent ones: a reviewer, the running stack and a second scenario.

**What we would do differently**

1. Write the concurrency, permission and "what about past data" cases into the acceptance criteria before generating code.
2. Run every story on the full stack before asking for review, with an end-to-end test for each one.
3. Open smaller pull requests. Generated ones are large ([#72](https://github.com/DukDani/CoastLine-TQS-Project/pull/72) adds more than 3,000 lines), and 11 of the 29
   approvals have no written comment, so nothing shows how deeply they were read.
4. Record each review finding when it is posted, including the rejected ones, so this analysis does not depend on
   reconstruction.
5. Estimate stories from the first sprint, and protect `Dev` from the first day.
