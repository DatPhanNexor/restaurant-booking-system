# ADR-001: Modular Monolith Over Microservices

- **Status:** Accepted
- **Date:** 2026-12-29

## Context

`restaurant-booking-system` is a single-restaurant web application supporting table reservations, menu catalog browsing, reservation-linked food ordering, VNPay Sandbox / pay-at-restaurant checkout, customer notifications, and an administration panel.

Splitting this codebase into multiple microservices would add distributed transaction complexity, service discovery, API gateways, multi-repo/multi-container deployment overhead, and debugging friction without providing real scale benefits for a single-venue booking system.

## Decision

Keep a single deployable **Spring Boot 4.0.6 Modular Monolith** packaged as one JAR (`restaurant-booking-system-0.0.1-SNAPSHOT.jar`), organized by **business feature modules** (`auth`, `restaurant`, `diningtable`, `menu`, `reservation`, `order`, `payment`, `notification`, `messaging`, `admin`, and `shared`), backed by one relational MySQL 8 database and one RabbitMQ 4 broker for asynchronous notification delivery.

## Consequences

- **Positive:** Atomic ACID transactions across reservations, food orders, payments, and transactional outbox rows; simple IntelliJ IDEA and Docker Compose setup; straightforward end-to-end debugging.
- **Trade-offs:** All modules scale together within one JVM process. Strict internal discipline is required to prevent spaghetti coupling — addressed directly by [ADR-002](ADR-002-spring-modulith-boundaries.md).
