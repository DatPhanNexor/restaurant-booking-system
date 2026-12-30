# ADR-003: Database Schema Management & Data Preservation Strategy

- **Status:** Accepted (with documented production upgrade path)
- **Date:** 2026-12-29

## Context

The application already operates against a populated persistent MySQL 8.0 volume (`restaurant-booking-system_restaurant_booking_mysql_data`) containing user accounts, 8 dining tables, 30 menu items across 6 categories, reservations, food orders, payments, notifications, and transactional outbox events.

Introducing Flyway mid-lifecycle requires carefully baselining live schemas, aligning Hibernate column naming/lengths across MySQL 8 and H2 tests, and validating both fresh and restored databases without risking existing local volume corruption.

## Decision

Retain Hibernate `spring.jpa.hibernate.ddl-auto=${JPA_DDL_AUTO:update}` paired with the idempotent `DemoDataInitializer` (gated by `app.demo-seed.enabled=${DEMO_SEED_ENABLED:true}` and disabled under the `test` profile), while keeping explicit JPA `@Table`, `@Column`, unique constraints, and foreign keys aligned across all entities.

## Consequences

- **Positive:** Zero risk of breaking or resetting the existing persistent MySQL volume; fast H2 (`create-drop`) automated tests; idempotent local demo seeding.
- **Limitation & Production Upgrade Path:** `ddl-auto=update` is NOT recommended for production deployments because it cannot safely express destructive column renames, data backfills, or reversible rollbacks. Before production deployment, capture an authoritative `mysqldump --no-data` baseline into `V1__initial_schema.sql`, introduce `spring-boot-starter-flyway` + `flyway-mysql`, verify migrations on both fresh and restored snapshots, and switch `spring.jpa.hibernate.ddl-auto=validate`.
