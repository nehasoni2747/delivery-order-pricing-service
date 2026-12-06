# Delivery Order and Pricing APIs

This repository contains two independently deployable Spring Boot services. The **Delivery Order API** owns order persistence; the stateless **Pricing and Eligibility API** owns delivery rules and tariff calculation. They communicate over REST and do not share a database.

For service-specific behavior, test details, and extension guidance, see the [Delivery Order API README](delivery-order-api/README.md) and [Pricing and Eligibility API README](pricing-eligibility-api/README.md).

## Run both services locally

Prerequisites: Java 21, Maven, and Docker Compose. From the repository root:

```bash
export POSTGRES_PASSWORD='your-local-password'
docker compose up --build
```

| Service | Port | Swagger UI | OpenAPI JSON | Health |
|---|---:|---|---|---|
| Delivery Order API | 8080 | <http://localhost:8080/swagger-ui.html> | <http://localhost:8080/v3/api-docs> | <http://localhost:8080/actuator/health> |
| Pricing and Eligibility API | 8081 | <http://localhost:8081/swagger-ui.html> | <http://localhost:8081/v3/api-docs> | <http://localhost:8081/actuator/health> |
| PostgreSQL | 5432 | — | — | — |

Stop the stack with `docker compose down`. The `postgres-data` volume is retained; `docker compose down -v` also removes the local database data.

To run the applications from Maven, keep the pricing service running in one terminal and the order service in another:

```bash
export POSTGRES_PASSWORD='your-local-password'
docker compose up -d postgres
mvn -f pricing-eligibility-api/pom.xml spring-boot:run
```

```bash
export POSTGRES_PASSWORD='same-local-password-as-above'
export SPRING_DATASOURCE_PASSWORD="$POSTGRES_PASSWORD"
export PRICING_BASE_URL=http://localhost:8081
mvn -f delivery-order-api/pom.xml spring-boot:run
```

## Local database

Only the Delivery Order API uses PostgreSQL. The Compose database settings are:

| Setting | Value |
|---|---|
| Host / port | `localhost:5432` from the host; `postgres:5432` between Compose services |
| Database | `delivery` |
| Username | `delivery` |
| Password | `POSTGRES_PASSWORD` environment variable |
| JDBC URL | `jdbc:postgresql://localhost:5432/delivery` |

Flyway applies the order database migrations at startup. The pricing service has no database.

## Configuration and production profile

Local defaults are in each service's `src/main/resources/application.yml`. Profile-specific production overrides are in:

- `delivery-order-api/src/main/resources/application-prod.yml`
- `pricing-eligibility-api/src/main/resources/application-prod.yml`

Activate them with `SPRING_PROFILES_ACTIVE=prod` for each service. Supply the order service's `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, and `PRICING_BASE_URL` through the deployment environment or secret manager. The pricing service reads its tariff defaults from `application.yml`; override them through Spring external configuration as needed.

These files are production configuration templates, not a complete production deployment. Provide secrets securely and configure the required platform controls (for example TLS, authentication/authorization, network policy, monitoring, and managed database operations) before production use.

## Pricing rules and service integration

The order API validates an order and its idempotency key, then requests an evaluation from `POST /api/v1/pricing/evaluations`. It persists an order only after pricing confirms eligibility, storing the final price and component breakdown so later pricing changes do not alter historical orders.

The pricing service validates the Dutch route, country, delivery type, and parcel weight; applies the maximum weight and configured weight bands; requires matching four-digit areas for same-day delivery; and applies the urban surcharge once when either endpoint matches a configured area. Tariffs are under `tariff` in the pricing service's `application.yml`. Urban areas are a list, so ranges can be added or removed through configuration without changing rule code.

## Build, tests, and coverage

Run each service's test and JaCoCo coverage checks from the repository root:

```bash
mvn -f pricing-eligibility-api/pom.xml clean verify
mvn -f delivery-order-api/pom.xml clean verify
```

JaCoCo reports are generated at `pricing-eligibility-api/target/site/jacoco/index.html` and `delivery-order-api/target/site/jacoco/index.html`. The build enforces minimum line coverage of 90% for pricing and 85% for orders; generated OpenAPI code is excluded.

The order service also has PostgreSQL integration tests, including migration and real-HTTP scenarios. They require Docker and the built pricing JAR:

```bash
mvn -f pricing-eligibility-api/pom.xml package -DskipTests
mvn -f delivery-order-api/pom.xml verify -Ppostgres-integration
```

## Assessment and design documents

The [Senior Java Developer Assessment](docs/Senior_Java_Developer_Assignment.pdf), [architecture](docs/architecture.md), [OpenAPI contracts](docs/openapi/), and [decision records](docs/decisions/) describe the requirements, interfaces, and implementation trade-offs. The service READMEs provide additional details on API outcomes, rules, tests, and known production work.
