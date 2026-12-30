---
description: Spring Boot 4.0.6 modular monolith architecture boundaries
---

# Spring Architecture Rules

- Keep the application a **simple modular monolith** under `com.restaurant.booking` organized by feature domain (`auth`, `restaurant`, `diningtable`, `reservation`, `menu`, `order`, `notification`, `messaging`, `admin`, `common`, `config`).
- **Controllers** handle HTTP routing, Bean Validation (`@Valid`), CSRF-protected form submissions, and passing `@AuthenticationPrincipal CustomUserDetails` identity into services. Never place complex business logic or raw SQL queries in controllers.
- **Services** own all authoritative business rules, server-side `BigDecimal` monetary calculation, authorization ownership checks, state transitions, and `@Transactional` boundaries. Never trust client-supplied prices, totals, roles, or user IDs.
- **Repositories** extend `JpaRepository` and encapsulate JPQL queries and pessimistic locking (`@Lock(LockModeType.PESSIMISTIC_WRITE)` on `DiningTable`, `Reservation`, and `OutboxEvent`).
- Keep branding strictly generic (`Restaurant Booking System` / `Hệ thống đặt bàn nhà hàng`, location `TP. Hồ Chí Minh, Việt Nam`, demo contact `0000 000 000 (Demo)` / `contact@example.com`).
