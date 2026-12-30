# ADR-004: Three-Container Local Demo Docker Architecture

- **Status:** Accepted
- **Date:** 2026-12-29

## Context

Docker Desktop displays every published container port as a clickable link. Publishing raw TCP MySQL (`3307:3306`) or AMQP (`5672:5672`) ports by default causes `ERR_INVALID_HTTP_RESPONSE` when developers click those links in Docker Desktop, while still needing phpMyAdmin immediately accessible alongside MySQL in a concise 3-container demo stack.

## Decision

1. Maintain Compose project `name: restaurant-booking-system` with strictly three default containers:
   - `restaurant-web` (`docker/web/Dockerfile`, image `restaurant-booking-system:local`, publishes `127.0.0.1:8080:8080`)
   - `restaurant-database` (`docker/database/Dockerfile`, image `restaurant-database:local`, MySQL 8.0 + phpMyAdmin 5.2.2 managed via `supervisord`, publishes `127.0.0.1:8081:80`)
   - `restaurant-rabbitmq` (`rabbitmq:4-management`, publishes `127.0.0.1:15672:15672`)
2. Keep MySQL (`3306`) and RabbitMQ AMQP (`5672`) strictly internal to Docker networks (`database-net`, `messaging-net`) in default Mode A (`SPRING_PROFILES_ACTIVE=docker`).
3. Provide an opt-in override file (`compose.external-ports.yaml`) that publishes `127.0.0.1:3307->3306` and `127.0.0.1:5672->5672` for Mode B (running Spring Boot from IntelliJ IDEA or `./mvnw spring-boot:run` using the `local` profile, or connecting external SQL clients).

## Consequences

- **Positive:** All three default Docker Desktop ports open working web UIs with zero HTTP errors; existing MySQL and RabbitMQ volumes remain preserved; seamless switching between Full Docker (Mode A) and IntelliJ IDEA / local Maven execution (Mode B).
- **Important Caveat:** Combining MySQL and phpMyAdmin inside `restaurant-database` via `supervisord` is explicitly documented as a **local demonstration convenience image**, NOT a recommended production topology (production should run managed MySQL or separate single-process containers without public phpMyAdmin).
