# AGENTS.md — instructions for AI coding agents

These rules apply to every AI assistant or agent working in this repository (Claude Code, Copilot,
Codex, ...). They must stay consistent with the QA Manual in `docs/`. If they conflict, the QA Manual wins;
update this file in the same PR.

## Repository layout

| Path | What |
|---|---|
| `backend/` | Spring Boot 4.1 / Java 21 REST API. Package per business module under `pt.ua.coastline` |
| `simulator/` | Fleet telemetry simulator (Spring Boot, publishes JSON over AMQP) |
| `frontend/` | React 19 + Vite + TypeScript + Tailwind |
| `docs/` | Reports (Product Specification, QA Manual), architecture, telemetry contract |
| `.github/` | CI workflow, Dependabot, PR template |

## Build and test commands

| Module | Command | Notes |
|---|---|---|
| backend | `./mvnw test` | Unit tests only (`*Test`), no Docker |
| backend | `./mvnw verify` | Unit + integration (`*IT`, Testcontainers, Cucumber), JaCoCo. Needs Docker |
| simulator | `./mvnw verify` | Same conventions as the backend |
| frontend | `npm ci && npm run lint && npm run build` | `build` also type-checks |
| all | `docker compose up --build` | Full stack |

## Architecture rules

- **Hexagonal telemetry.** Business logic depends only on `telemetry.domain.TelemetryHandler` and
  `TelemetryReading`. Transport code (AMQP, MQTT, ...) lives in `telemetry.adapter.*` only.
  The wire format is in `docs/telemetry-contract.md`. Do not change it without updating both the simulator and the adapter.
- **Schema changes go through Flyway** (`backend/src/main/resources/db/migration/V<n>__*.sql`).
  Never edit an applied migration; add a new one. `ddl-auto` stays `validate`.
- Controllers are thin and return DTOs (records), never JPA entities.
- Seed data is synthetic and fictional. Vehicle codes in `V2__seed_vehicles.sql` must match `simulator/application.yml`.

## Code style

- Java: 4-space indent, constructor injection (`@RequiredArgsConstructor` or an explicit constructor), records for DTOs/messages,
  no field `@Autowired` in production code, no wildcard imports.
- TypeScript: strict mode, functional components and hooks, API calls only through `src/api/*`.
- Keep methods small; prefer clear names over comments; comment the *why*.

## Test rules

- Unit tests: `*Test.java`, no Spring context unless it is a slice (`@WebMvcTest`). Use Mockito for collaborators.
- Integration tests: `*IT.java`, run by Failsafe, use `TestcontainersConfiguration` (Postgres + RabbitMQ).
- Acceptance criteria of core stories: Gherkin in `backend/src/test/resources/features/`, steps in `pt.ua.coastline.bdd`.
- Every bug fix includes a test that fails before the fix.
- Do not weaken, skip or delete existing tests to make a build pass.

## Definition of Done

1. Acceptance criteria are covered by tests (Gherkin for core stories).
2. `./mvnw verify` and `npm run build` pass locally; CI is green.
3. SonarCloud quality gate passes on new code.
4. The PR follows `.github/pull_request_template.md`, including the AI-usage section.
5. A human team member has reviewed and approved the PR.

## Hard rules for agents

- **Agents never merge** and never push to `main` or `Dev`. Branch from `Dev` and open a PR into `Dev` from a feature
  branch named `<JIRA-KEY>-short-description`. Only the release PR takes `Dev` into `main`.
- Put the Jira key in commit messages: `CL-12: short imperative summary`.
- **No secrets, credentials or personal data** in code, prompts, logs or test data. Use synthetic data.
- Do not disable quality gates, linters or tests, and do not add `@Disabled` without a linked Jira issue.
- When generating from a specification (Gherkin / OpenSpec), include the acceptance criteria in the input and
  reference the spec in the PR description.
