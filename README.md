# Logistics Operations API

**Java 21 · Spring Boot · Apache Kafka patterns · observability · microsserviços-ready backend**

A Java 21 and Spring Boot portfolio project for delivery tracking and operational incident management. It demonstrates REST API design, domain rules, bean validation, standardized error responses, automated tests, health checks, Docker packaging, and a tested Kafka reliability module: idempotent consumer, dead-letter policy, transactional outbox and event metrics.

> This is an original portfolio project with sample operational concepts. It does not contain real customer, driver, address, or company data, and it is not presented as a production logistics platform.


## Recruiter snapshot

- **Role fit:** Senior Java / Backend / Full-stack Engineer.
- **Proof in this repo:** Java 21, Spring Boot, REST API design, domain rules, Bean Validation, `ProblemDetail` errors, Actuator health checks, automated tests, Docker, and Kafka reliability patterns (idempotency, DLQ, transactional outbox, metrics) in `src/main/java/com/andersondom/logistics/events` with design notes in [docs/KAFKA_OBSERVABILITY.md](docs/KAFKA_OBSERVABILITY.md).
- **Measured locally:** 7 tests run, 0 failures, 0 errors, 0 skipped.
- **Honest scope:** portfolio project with in-memory storage and sample data; production evolution is listed below.

## Problem

Operations teams need a reliable way to register deliveries, enforce valid status transitions, report incidents, and identify deliveries that require attention before a promised time is missed.

This API models that workflow with:

- delivery creation with unique tracking codes;
- explicit delivery status transitions;
- operational incidents linked to deliveries;
- incident resolution;
- a transparent, rule-based delivery risk assessment;
- validation and RFC 9457-style `ProblemDetail` error responses.

## Stack

- Java 21
- Spring Boot 4.2.0
- Spring Web MVC
- Jakarta Bean Validation
- Spring Boot Actuator
- JUnit 5, Spring Boot Test, and MockMvc
- Maven
- Docker and Docker Compose

## Architecture

```text
REST controllers
      |
      v
LogisticsService  --->  domain records and status rules
      |
      v
In-memory concurrent maps (portfolio scope)
```

The service layer owns the operational rules. Controllers handle HTTP concerns and request validation, while a global exception handler maps domain failures to consistent problem responses.

## API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/v1/deliveries` | Create a delivery |
| `GET` | `/api/v1/deliveries?status=IN_TRANSIT` | List deliveries, optionally by status |
| `GET` | `/api/v1/deliveries/{id}` | Get one delivery |
| `PATCH` | `/api/v1/deliveries/{id}/status` | Apply a valid status transition |
| `GET` | `/api/v1/deliveries/{id}/risk` | Assess operational risk |
| `POST` | `/api/v1/deliveries/{id}/incidents` | Report an incident |
| `GET` | `/api/v1/deliveries/{id}/incidents` | List incidents for a delivery |
| `PATCH` | `/api/v1/incidents/{id}/resolve` | Resolve an incident |
| `GET` | `/actuator/health` | Health check |

### Create a delivery

```bash
curl -X POST http://localhost:8080/api/v1/deliveries \
  -H 'Content-Type: application/json' \
  -d '{
    "trackingCode": "BR-100",
    "originHub": "Londrina Hub",
    "destinationCity": "Curitiba",
    "promisedAt": "2027-01-10T18:00:00Z"
  }'
```

### Report an incident

```bash
curl -X POST http://localhost:8080/api/v1/deliveries/{delivery-id}/incidents \
  -H 'Content-Type: application/json' \
  -d '{
    "severity": "HIGH",
    "summary": "Route congestion near the destination hub"
  }'
```

## Run locally

Requirements: Java 21 and Maven 3.9+.

```bash
mvn test
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

## Run with Docker

```bash
docker compose up --build
```

## Tests

The automated test suite covers:

- duplicate tracking-code rejection;
- valid and invalid status transitions;
- risk escalation from a critical incident;
- risk reduction after incident resolution;
- delivery creation and status update through HTTP;
- validation errors as `ProblemDetail`;
- not-found responses as `ProblemDetail`.

Verified locally with Java 21 and Maven: **7 tests run, 0 failures, 0 errors, 0 skipped**.

## Design decisions

- **Records for domain data** keep delivery and incident values immutable; updates create new values.
- **Explicit state transitions** prevent impossible jumps such as `CREATED -> DELIVERED`.
- **Clock injection in the service** makes time-dependent risk rules deterministic in unit tests.
- **ProblemDetail responses** give API clients stable titles, statuses, details, and field-level validation errors.
- **Actuator exposure is limited** to health and info endpoints.

## Limitations and production evolution

This portfolio version intentionally uses in-memory storage. Data is lost when the process restarts, and multiple instances would not share state.

A production version should add:

- PostgreSQL persistence with migrations and transactional boundaries;
- authentication, authorization, and audit trails;
- idempotency keys for write operations;
- pagination and filtering for large delivery volumes;
- Kafka broker wiring for status and incident events (reliability patterns already implemented and tested in the `events` package; production wiring documented in `docs/KAFKA_OBSERVABILITY.md`);
- distributed tracing, structured logs, metrics, and alerting;
- rate limiting and API versioning governance;
- integration with carrier, routing, notification, and proof-of-delivery systems.


## Interview pitch

> This project shows my core backend work: a Java 21 and Spring Boot API for delivery tracking and operational incidents. I focused on explicit status transitions, validation, consistent `ProblemDetail` errors, risk rules and automated tests. It is intentionally in-memory for portfolio scope; in production I would add PostgreSQL, authentication, idempotency, pagination, Kafka events and observability.

**Como apresento em português:** “Esse projeto mostra meu núcleo Java/Spring Boot: API REST, regra de domínio, validação, erro padronizado, teste automatizado e Docker. É portfólio com memória; em produção, eu evoluiria com PostgreSQL, autenticação, idempotência, Kafka e observabilidade.”

## License

MIT
