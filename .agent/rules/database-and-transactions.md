---
description: MySQL schema, phpMyAdmin, JPA transactions, pessimistic locking, and outbox rules
---

# Database and Transactions Rules

- Use MySQL 8.0 (`utf8mb4_unicode_ci`, `Asia/Ho_Chi_Minh`) as the authoritative database and `phpmyadmin:5.2.2` (`127.0.0.1:8081`) for local database inspection.
- Use `BigDecimal` (`precision = 12, scale = 2`) for all monetary values (`menu_items.price`, `food_orders.total_amount`, `food_order_items.unit_price_snapshot`, `line_total`). Never use `float` or `double`.
- Preserve historical order prices and dish names in `food_order_items` snapshots; prefer disabling menu items over physically deleting referenced rows.
- Protect concurrent table bookings via `@Transactional(isolation = Isolation.READ_COMMITTED)` + `@Lock(LockModeType.PESSIMISTIC_WRITE)` on `DiningTable`. Protect concurrent reservation cancellation vs food-order placement via `PESSIMISTIC_WRITE` on `Reservation`.
- Persist `OutboxEvent` in the same DB transaction as business state changes, lock outbox rows during relay, and verify RabbitMQ publisher confirms before marking `PUBLISHED`.
- Never execute `docker compose down -v` automatically; preserve persistent volumes across restarts.
