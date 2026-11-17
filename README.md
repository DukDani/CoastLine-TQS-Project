# CoastLine — TQS Project (Group 35)

[![CI](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/ci.yml/badge.svg)](https://github.com/DukDani/CoastLine-TQS-Project/actions/workflows/ci.yml)

## 1. Project abstract

**CoastLine** is a light-mobility *fleet-as-a-service* platform. A specialised operator runs a fleet of
e-bikes, e-scooters, cargo bikes and adapted bikes for an institutional client (a fictional coastal
municipality). Residents and visitors use the vehicles for short trips between hubs, under zone rules.

> **Concretization:** _TODO — confirm the wording approved at checkpoint I1 (e.g. municipal concession
> with zones, policy engine, dynamic pricing and rebalancing, as in the [architecture](docs/general_architecture.png))._

### Architecture

![General architecture](docs/general_architecture.png)

| Module | Tech | Purpose |
|---|---|---|
| [`backend/`](backend) | Spring Boot 4 · Java 21 · PostgreSQL · Flyway | REST API and business modules |
| [`frontend/`](frontend) | React 19 · Vite · Tailwind | Web UI for users, operators and the client |
| [`simulator/`](simulator) | Spring Boot 4 · Java 21 | Fleet telemetry simulator, publishes to RabbitMQ |
| RabbitMQ | `rabbitmq:4-management` | Integration interface for telemetry ([contract](docs/telemetry-contract.md)) |

Walking-skeleton slice: **simulator → RabbitMQ → backend telemetry adapter → Postgres → `GET /api/vehicles` → Fleet page**.

## 2. Project team

| Name | Role |
|---|---|
| _TODO_ | Team Coordinator |
| _TODO_ | Product Owner |
| _TODO_ | QA Engineer |
| _TODO_ | DevOps Master |

All members are developers.

## 3. Project bookmarks

| Resource | Link |
|---|---|
| Jira backlog | _TODO_ |
| Xray test plan | _TODO_ |
| Static analysis (SonarCloud) | _TODO_ |
| API documentation (Swagger UI) | `http://<host>:8080/swagger-ui.html` |
| Observability dashboard | _TODO (I4+)_ |
| Deployed application | _TODO (I3)_ |
| Product Specification report | [`docs/`](docs) |
| QA Manual | [`docs/`](docs) |

## Quick start

Requires Docker.

```bash
docker compose up --build        # optional: cp .env.example .env to override credentials
```

| Service | URL |
|---|---|
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080/api/vehicles |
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
```

See [CONTRIBUTING.md](CONTRIBUTING.md) for the workflow and [AGENTS.md](AGENTS.md) for AI agent instructions.
