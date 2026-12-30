# ADR-002: Enforcing Module Boundaries with Spring Modulith 2.0.10

- **Status:** Accepted
- **Date:** 2026-12-29

## Context

Without automated architectural checks, package-by-feature monoliths quickly accumulate circular dependencies and direct cross-module repository coupling (for example, `diningtable` querying `ReservationRepository`, `reservation` querying `FoodOrderRepository` and `PaymentRepository`, or `auth` querying `ReservationService`).

## Decision

Adopt **Spring Modulith 2.0.10** (compatible with Spring Boot 4.0.6 / Java 21):

1. Annotate all 11 modules with `@ApplicationModule` in `package-info.java` and explicit `allowedDependencies`.
2. Mark only `shared` as `ApplicationModule.Type.OPEN` (`allowedDependencies = {}`) for technical cross-cutting infrastructure (`config`, `exception`, `web`, `util`). All 10 business modules remain **CLOSED**.
3. Place controllers, JPA repositories, internal adapters, and messaging specs inside each module's `internal/` subpackage so other modules cannot import them.
4. Break all cross-module cycles with explicit Java Core Dependency Inversion ports (SPIs):
   - `shared.web.GlobalModelContributor`
   - `auth.ProfileStatsContributor`
   - `restaurant.HomeShowcaseContributor`
   - `diningtable.TableReservationLookup`
   - `reservation.ReservationCancellationHook` & `ReservationDetailContributor`
   - `order.OrderCancellationHook` & `OrderDetailContributor`
   - `messaging.OutboxEventSpec`
5. Move domain event contracts (`ReservationConfirmedEvent`, `FoodOrderPlacedEvent`, `FoodOrderStatusChangedEvent`, `PaymentConfirmedEvent`) into their owning modules' public roots.
6. Enforce boundaries automatically on every `mvnw verify` run via `ModularityTests` (`ApplicationModules.of(RestaurantBookingSystemApplication.class).verify()`) and generate authoritative PlantUML diagrams under `docs/architecture/modulith/`.

## Consequences

- **Positive:** Acyclic 8-level module DAG verified at test time; zero repository leakage across module boundaries; isolated `@ApplicationModuleTest` execution (`DiningTableModuleTest`).
- **Trade-offs:** Cross-module entities referenced by JPA `@ManyToOne` foreign keys remain at module roots to preserve relational integrity and existing MySQL schemas without redundant ID-only indirection.
