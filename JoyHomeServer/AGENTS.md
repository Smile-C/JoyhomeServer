# Repository Guidelines

## Project Structure & Module Organization

JoyHomeServer is a Java 17 Spring Boot application using MyBatis-Plus, MySQL, JWT authentication, and WebSocket presence updates.

- `src/main/java/com/smile/joyhomeserver/`: application source. HTTP endpoints belong in `controller`, business logic in `service` and `service/impl`, database access in `mapper`, persisted models in `entity`, and request/response objects in `dto`.
- `common` contains shared responses, authentication helpers, and exception handling; `config` and `websocket` configure presence connections.
- `src/main/resources/application.properties`: runtime configuration.
- `src/test/java/com/smile/joyhomeserver/`: service, mapper, and application tests.
- `joyhome_schema.sql` and `sql/`: schema and incremental database changes. `api.md` documents endpoints; `deploy/` contains deployment configuration.

## Build, Test, and Development Commands

Use the Maven wrapper with JDK 17 installed (`mvnw.cmd` on Windows):

- `./mvnw spring-boot:run`: start the server locally, on port 8080 by default.
- `./mvnw clean package`: compile, run tests, and build the executable JAR in `target/`.
- `./mvnw test`: run the full test suite; Spring context tests require a configured MySQL database.
- `./mvnw -Dtest=PresenceServiceTests test`: run standalone presence tests without a database.

## Coding Style & Naming Conventions

Follow existing Java conventions: four spaces per indentation level, braces on the declaration line, `PascalCase` class names, and `camelCase` methods and fields. Keep packages lowercase. Use descriptive suffixes such as `Controller`, `Service`, `ServiceImpl`, `Mapper`, and `Request`. Prefer constructor injection and the existing `Result` and `BusinessException` patterns. No formatter or lint plugin is configured in `pom.xml`; match surrounding code.

## Testing Guidelines

Tests use JUnit Jupiter and Spring Boot testing support. Name classes `*Tests` and methods after observable behavior, such as `heartbeatMarksUserOnline`. Database tests use `@SpringBootTest` and `@Transactional`; configure a dedicated test database with the required schema. Add regression coverage for changed behavior. No enforced coverage threshold is configured.

## Commit & Pull Request Guidelines

Recent commits use `[Feature]` followed by a short Chinese description. Follow that convention for features and keep commits focused. Pull requests should describe behavior changes, link relevant issues, and record validation commands and results. Include API examples for endpoint changes, update `api.md`, and document required SQL migrations or configuration changes.

## Security & Configuration

Configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` through environment variables. Keep real credentials out of commits and deployment examples. Set a deployment-specific JWT secret before running outside local development.
