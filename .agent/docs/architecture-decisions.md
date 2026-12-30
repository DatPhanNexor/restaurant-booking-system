# Architecture Decisions — Restaurant Booking System

## ADR-01: Modular Monolith with Spring Boot 4.0.6 & Java 21 LTS
- Standardized Java **21 LTS** across `pom.xml`, `Dockerfile`, and GitHub Actions with Spring Boot `4.0.6` and zero Lombok.
- Package-by-feature modules under `com.restaurant.booking`: `auth`, `restaurant`, `diningtable`, `reservation`, `menu`, `order`, `payment`, `notification`, `messaging`, `admin`, `common`, `config`.

## ADR-02: Neutral Generic Product Identity & Bilingual VI / EN Support
- Canonical display identity: `Restaurant Booking System` / `Hệ thống đặt bàn nhà hàng`, location `TP. Hồ Chí Minh, Việt Nam`, hotline `0000 000 000`, email `contact@example.com`, demo users `customer@example.com` and `admin@example.com`, codes `RSV-...`, `ORD-...`, `PAY...`.
- Full VI (default) and EN localization via `i18n/messages*.properties`, `CookieLocaleResolver` (`RBS_LANG`), `LocaleSwitchController` (with open-redirect protection), bilingual menu fields (`name_en`, `description_en`), and locale-aware VND formatting (`FormatHelper`) without currency conversion.

## ADR-03: Food Menu, Reservation-Linked Ordering & VNPay Sandbox Payment
- Session cart stores ONLY `menuItemId -> quantity`; order totals and payment amounts are strictly calculated server-side in `BigDecimal(12, 2)` from persisted database records.
- Supports `PAY_AT_RESTAURANT` and `VNPAY_SANDBOX` (v2.1.0, ASCII-sorted parameters, `vnp_Amount = VND * 100`, `HmacSHA512` verified in constant time).
- Browser Return URL (`/payments/vnpay/return`) is display-only and never transitions a payment to `PAID`; authoritative `PAID` confirmation occurs strictly inside server-side IPN (`/payments/vnpay/ipn`) under `PESSIMISTIC_WRITE` row locking with idempotency and no-downgrade guarantees.
- Paid orders and reservations with paid orders block online cancellation with a clear notice because automated refunds are out of scope.

## ADR-04: Docker Compose 3-Container Local-Demo Architecture & Web-Only Default Ports
- Unified Compose project `restaurant-booking-system` running strictly 3 containers with consistent `restaurant-` prefix: `restaurant-web` (`restaurant-booking-system:local`, HTTP `127.0.0.1:8080:8080`), `restaurant-database` (`restaurant-database:local`, HTTP `127.0.0.1:8081:80`), and `restaurant-rabbitmq` (`rabbitmq:4-management`, HTTP `127.0.0.1:15672:15672`).
- Default configuration publishes ONLY HTTP web UI ports so clicking any port in Docker Desktop opens a functional web interface (eliminating `ERR_INVALID_HTTP_RESPONSE` on raw MySQL port clicks); MySQL (`3306`) and AMQP (`5672`) communicate strictly over isolated Docker bridges (`database-net`, `messaging-net`). Optional `compose.external-ports.yaml` exposes `3307`/`5672` on demand for external desktop clients.
- `restaurant-database` (`docker/database/Dockerfile`) builds from official `mysql:8.0` (Oracle Linux 9.7, MySQL 8.0.46) + official `phpmyadmin:5.2.2` stage supervised by `supervisord` with SIGTERM graceful shutdown and a dual MySQL + phpMyAdmin healthcheck. Explicitly documented as a **local-demo convenience image** rather than a production deployment pattern.
- Named volumes `restaurant_booking_mysql_data` and `restaurant_booking_rabbitmq_data` natively map to the pre-existing `restaurant-booking-system_*` volumes while working out-of-the-box on fresh clones.
- Retained Hibernate `ddl-auto=update` + idempotent `DemoDataInitializer` rather than forcing an unverified Flyway baseline refactor onto the live populated MySQL volume; limitation is documented clearly.

## ADR-05: Hardened Transactional Outbox + RabbitMQ Publisher Confirms
- Shared durable exchange (`restaurant.reservation.exchange`) and durable queue (`restaurant.reservation.notification.queue`) serve `ReservationConfirmedEvent`, `FoodOrderPlacedEvent`, `FoodOrderStatusChangedEvent`, and `PaymentConfirmedEvent` with correlated publisher confirms, mandatory returns, row-level `PESSIMISTIC_WRITE`, idempotent consumer deduplication (`UNIQUE notifications.event_id`), and 3-attempt retry into `restaurant.reservation.notification.dlq`.

## ADR-06: Premium Light / Dark / System UI & Asset Management
- Pre-paint inline theme script avoids FOUC; CSS custom properties drive full Light and Dark themes without `filter: invert()`.
- Dedicated `.about-layout` / `.split-feature-layout` CSS grids (`minmax(0, 1fr)`, `min-width: 0`) eliminate image-text overlap across 390–1920 px widths.
- Lightweight GPU-composited 3D card depth, fail-safe IntersectionObserver reveals, and desktop-only pointer tilt respect `prefers-reduced-motion`.
- All 36 local images (27 CC-licensed real photographs + 9 transparently documented synthetic demo assets) are tracked with SHA-256 hashes in `docs/assets/image-sources.md`.
