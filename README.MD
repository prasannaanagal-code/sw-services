# SW-Services

Sewerage-connection microservice for the [DIGIT](https://www.digit.org/) e-governance platform — containerised, locally runnable, and adapted from the upstream [eGov municipal-services](https://github.com/egovernments/municipal-services) module.

[![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.2.6-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-boot)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)](https://docs.docker.com/compose/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-13-336791?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Kafka](https://img.shields.io/badge/Apache%20Kafka-7.4-231F20?logo=apachekafka&logoColor=white)](https://kafka.apache.org/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

---

## Table of contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Quick start](#quick-start)
- [Configuration](#configuration)
- [API reference](#api-reference)
- [Connection lifecycle](#connection-lifecycle)
- [Project structure](#project-structure)
- [Local development (without Docker)](#local-development-without-docker)
- [Verification](#verification)

---

## Overview

**SW-Services** (Sewerage Water Services) manages the full lifecycle of municipal sewerage connections — from a citizen's application through field verification, engineering approval, and activation. It is one of the business microservices in the DIGIT stack, used by 2,000+ Indian Urban Local Bodies (ULBs).

Core capabilities:

- Apply for new sewerage connections against an existing property
- Search applications and active connections by criteria
- Drive applications through a configurable workflow (apply → verify → approve → activate)
- Emit Kafka events for downstream notification, billing, and audit consumers
- Generate documents (estimation letter, sanction letter) via the DIGIT PDF service

This repository is a **self-contained, Docker-deployable fork** of the upstream module. It includes local stubs that let the service boot without the full DIGIT cloud stack and SQL-migration fixes that the upstream version requires.

---

## Architecture

### Deployed stack

```
┌─────────────────────────────────────────────────────────────┐
│                  Docker network: sw-network                 │
│                                                             │
│  ┌──────────────┐   ┌──────────────┐   ┌──────────────┐    │
│  │ sw-postgres  │   │ sw-zookeeper │   │   sw-kafka   │    │
│  │  :5432       │   │  :2181       │   │   :9092      │    │
│  └──────┬───────┘   └──────┬───────┘   └──────┬───────┘    │
│         │                  └──────────────────┘             │
│  ┌──────▼─────────────────────────────────────────────┐     │
│  │                    sw-service                      │     │
│  │  Spring Boot 2.2.6 · Java 17 · port 8091           │     │
│  └────────────────────────────────────────────────────┘     │
└─────────────────────────────────────────────────────────────┘
                            │
                            ▼ HTTPS
              External DIGIT services (dev.digit.org)
       MDMS · IDGen · Workflow · Property · User · Notification
```

### Position in DIGIT

```
┌────────────────── UI layer ──────────────────┐
│        Citizen portal · Officer console      │
├──────────────── Business services ───────────┤
│   sw-services   ws-services   pt-services    │
├──────────────── Core services ───────────────┤
│   MDMS · IDGen · Workflow · User · Filestore │
├──────────────── Infrastructure ──────────────┤
│        PostgreSQL · Kafka · Redis            │
└──────────────────────────────────────────────┘
```

---

## Tech stack

| Layer            | Technology                                           |
| ---------------- | ---------------------------------------------------- |
| Language         | Java 17 (compiled at source/target Java 11)          |
| Framework        | Spring Boot 2.2.6                                    |
| Build            | Maven 3.9 (multi-stage Docker build, no host Maven)  |
| Database         | PostgreSQL 13                                        |
| Migrations       | Flyway                                               |
| Messaging        | Apache Kafka 7.4 (Confluent) + Zookeeper             |
| API docs         | SpringFox Swagger 2                                  |
| Container        | Docker + Docker Compose                              |
| Logging / trace  | eGov tracer (Log4j2 2.17.1)                          |

---

## Quick start

> **Prerequisites:** Docker 24+ and Docker Compose v2. Nothing else — Java and Maven run inside the build container.

```bash
# 1. Clone the repository
git clone <your-fork-url> sw-services
cd sw-services

# 2. Create local environment file
cp .env.example .env
# (edit .env if you need different DB credentials or DIGIT host)

# 3. Build images and start the full stack
docker compose up --build

# 4. (in another shell) wait ~20 s, then verify health
curl http://localhost:8091/sw-services/actuator/health
# → {"status":"UP"}
```

Stop and remove everything (containers + volumes):

```bash
docker compose down -v
```

---

## Configuration

All runtime config is supplied via environment variables — see [`.env.example`](.env.example) for the full list. The most important ones:

| Variable                       | Purpose                                         | Default                |
| ------------------------------ | ----------------------------------------------- | ---------------------- |
| `DB_HOST` / `DB_PORT`          | PostgreSQL location (inside the compose network) | `postgres` / `5432`    |
| `DB_NAME`                      | Database name                                   | `rainmaker_new`        |
| `DB_USER` / `DB_PASSWORD`      | DB credentials                                  | `postgres` / `postgres`|
| `KAFKA_BOOTSTRAP_SERVERS`      | Kafka broker (in-network)                       | `kafka:29092`          |
| `SERVER_PORT`                  | Host port for the service                       | `8091`                 |
| `EGOV_*_HOST`                  | URLs for upstream DIGIT services                | `https://dev.digit.org/` |

For deeper Spring tuning, see [`src/main/resources/application.properties`](src/main/resources/application.properties) — most values can be overridden via `SPRING_*` environment variables.

---

## API reference

Base path: `/sw-services/swc/`

| Method | Endpoint   | Purpose                                           |
| :----: | ---------- | ------------------------------------------------- |
| `POST` | `_create`  | Apply for a new sewerage connection               |
| `POST` | `_search`  | Search applications / active connections          |
| `POST` | `_update`  | Move application through workflow (verify, approve, activate) |

**Postman collection** with example request bodies: [`sw-services-postman.json`](sw-services-postman.json) — import into Postman and the requests are pre-wired to `http://localhost:8091`.

**Swagger contract** (upstream): [water-sewerage-services.yaml](https://github.com/egovernments/municipal-services/blob/master/docs/water-sewerage-services.yaml).

### Kafka topics

| Direction | Topic                              | Used for                                           |
| :-------: | ---------------------------------- | -------------------------------------------------- |
| Producer  | `save-sw-connection`               | New application created                            |
| Producer  | `update-sw-connection`             | Application updated                                |
| Producer  | `update-sw-workflow`               | Workflow process-instance change                   |
| Producer  | `egov.core.notification.sms`       | SMS notification dispatch                          |
| Producer  | `egov.core.notification.email`     | Email notification dispatch                        |
| Consumer  | `editnotificationsewerage`         | In-app edit notification                           |
| Consumer  | `egov.collection.payment-create`   | Payment-completed event from billing               |

---

## Connection lifecycle

```
Applied ──► Verified ──► Approved ──► Activated
   │            │            │            │
Citizen   Field officer  Engineer     System
```

Each transition is driven by a workflow action through `_update` and emits a Kafka event for downstream consumers (notifications, billing, audit).

---

## Project structure

```
sw-services/
├── src/
│   └── main/
│       ├── java/org/egov/swservice/
│       │   ├── SwServiceApplication.java     # Spring Boot entrypoint
│       │   ├── web/                          # Controllers & request models
│       │   ├── service/                      # Business logic
│       │   ├── repository/                   # Persistence + row mappers
│       │   ├── validator/                    # Request / state validators
│       │   ├── workflow/                     # Workflow integration
│       │   ├── producer/ · consumer/         # Kafka I/O
│       │   ├── notification/                 # SMS / email composition
│       │   └── config/ · util/               # Config beans, helpers
│       └── resources/
│           ├── application.properties        # Default config
│           ├── db/migration/ddl/             # Flyway SQL migrations
│           └── workflowconfigs/              # Workflow JSON definitions
├── Dockerfile                # Multi-stage build (Maven → JRE Alpine)
├── docker-compose.yml        # Postgres + Zookeeper + Kafka + sw-service
├── pom.xml                   # Maven build
├── .env.example              # Environment template
├── sw-services-postman.json  # API collection
├── docs/
│   └── deployment_journey.md # Notes from the initial dockerisation
├── CHANGELOG.md
└── README.md
```

---

## Local development (without Docker)

If you prefer running the JVM directly while keeping Postgres + Kafka in containers:

```bash
# 1. Bring up just the infra
docker compose up -d postgres kafka zookeeper

# 2. Build the JAR
./mvnw clean package -DskipTests
#   (or: mvn clean package -DskipTests if you have Maven installed)

# 3. Run with your local profile
java -jar target/sw-services-*.jar \
  --spring.datasource.url=jdbc:postgresql://localhost:5432/rainmaker_new \
  --spring.kafka.bootstrap-servers=localhost:9092
```

The service binds to `http://localhost:8091/sw-services/`.

---

## Verification

After `docker compose up --build`:

```bash
# 1. All four containers healthy
docker compose ps

# 2. Service health
curl -s http://localhost:8091/sw-services/actuator/health
# → {"status":"UP"}

# 3. API reachability (returns a valid empty-result envelope)
curl -s -X POST http://localhost:8091/sw-services/swc/_search \
  -H 'Content-Type: application/json' \
  -d '{"RequestInfo":{"apiId":"test","ver":"1","action":"NA","authToken":"dummy"}}'

# 4. Database — Flyway should have applied all migrations
docker exec -it sw-postgres psql -U postgres -d rainmaker_new \
  -c "select version, description, success from flyway_schema_history order by installed_rank;"
```

---
