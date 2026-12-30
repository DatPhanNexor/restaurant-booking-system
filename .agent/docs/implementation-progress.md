# Implementation Progress Log

## V1 & V2 Baseline (Completed)
- Modular monolith migration (`com.restaurant.booking`), Spring Security 7, transactional reservation locking (`PESSIMISTIC_WRITE`), RabbitMQ transactional outbox with correlated publisher confirms & DLQ, 6-category 30-dish Vietnamese menu, reservation-linked food ordering (`BigDecimal` + historical snapshots + `idempotency_key`), 36 unique local images (`docs/assets/image-sources.md`), phpMyAdmin 5.2.2, and Playwright Chromium suite.

## V3 Principal Engineering — Premium 3D UI/UX & Payment Release (Completed — 2026-12-29)
- **P0 — Critical Layout, Footer, Cleanup & Docker Naming:** DONE.
  - Root-cause fixed About page (and Menu/Table detail) image-text overlap by replacing conflicting `.card-media` (`aspect-ratio` + `height: 100%`) with `.about-layout` / `.split-feature-layout` (`minmax(0, 1fr)`) and upgrading `.grid-2`/`.grid-3`/`.grid-4` to `minmax(0, 1fr)`; geometrically verified across 7 widths (`390, 768, 1024, 1280, 1366, 1440, 1920`).
  - Redesigned responsive 4-column navy-blue (Light) / deep-slate (Dark) footer with dynamic copyright year (`© 2026`), demo-data disclosure, zero dead links, zero tech-stack badges, and zero prohibited course text.
  - Removed all prohibited course-identifying strings from active templates, metadata, seed/DB rows, README, docs, and `.agent/` files.
  - Standardized Docker Compose under project `restaurant-booking` (`restaurant-app`, `restaurant-db`, `restaurant-pma`, `restaurant-mq`) with 3 logical group labels (`application`, `database`, `messaging`) and isolated `database-net` / `messaging-net` bridges while preserving existing persistent MySQL & RabbitMQ volumes via local `compose.override.yaml` (gitignored).
- **P1 — VI / EN Internationalization, Light / Dark / System & VNPay Sandbox Payment:** DONE.
  - Implemented `I18nConfig` (`CookieLocaleResolver` `RBS_LANG`), `LocaleSwitchController` (strict open-redirect guard), `FormatHelper` (VND without conversion + locale dates), UTF-8 `messages*.properties`, bilingual `MenuCategory`/`MenuItem` (`name_en`, `description_en`), bilingual enums, translated Bean Validation errors, and topbar `VI | EN` segmented control.
  - Implemented pre-paint anti-FOUC Light / Dark / System switcher (Sun / Moon / Monitor, `localStorage`, OS `prefers-color-scheme` listener, full CSS custom property dark theme without `filter: invert()`).
  - Implemented `com.restaurant.booking.payment` (`Payment`, `PaymentStatus`, `PaymentMethod`, `PaymentRepository`, `VnpayProperties` with redacted secret, `VnpayClient` v2.1.0 HMAC-SHA512, `PaymentService`, `PaymentController`) with display-only Return URL, authoritative server-side IPN (idempotent, no-downgrade of `PAID`), paid-order cancellation blocking, `PaymentConfirmedEvent` on RabbitMQ, customer payment pages (`/orders/{id}/payment`, `/payments`, `/payments/{id}`), and admin inspection (`/admin/payments`).
- **P2 — Lightweight 3D Visual Depth & Visual QA:** DONE.
  - Added layered shadows, floating hero orbs, glassmorphic header/badges, smooth image zoom, fail-safe scroll lift (fixing below-the-fold visibility on full-page captures), desktop-only pointer tilt, and strict `prefers-reduced-motion` support.
  - Inspected 15 real screenshots under `e2e/qa-screenshots/` and fixed below-fold scroll-reveal opacity and Vietnamese copyright year formatting (`© 2026`).
- **P3 — Full Runtime Verification & Documentation:** DONE.
  - Maven `.\mvnw.cmd -B clean verify` (JDK 21.0.12): **27/27 PASS**.
  - Docker Compose 4 services (`restaurant-app`, `restaurant-db`, `restaurant-pma`, `restaurant-mq`): **4/4 Up (healthy)**, `/actuator/health` = `UP`, 100% persistent volume data preserved.
  - MySQL live concurrency test: **PASS** (1 `302` / 1 `409 Conflict`).
  - Playwright E2E regression suite (`e2e`: `npm test`): **8/8 PASS** (all 7 viewports, VI/EN, Light/Dark/System, payment flows, RBAC, RabbitMQ notifications, phpMyAdmin).
  - Headed Chromium desktop demonstration (`e2e`: `npm run demo:headed`): executed and verified.
  - Updated `README.md`, `docs/**`, `.agent/**`, and `.agent/docs/final-verification.md`.

## Docker Compose Final Engineering Refactor (Completed — 2026-12-29)
- Standardized Compose project name to `restaurant-booking-system` in `compose.yaml` (removed temporary local `compose.override.yaml`).
- Configured 3 default core containers with clear unabbreviated names (`spring-boot`, `mysql-database`, `rabbitmq`) and moved `phpmyadmin` into optional Docker Compose profile `database-admin` (`docker compose --profile database-admin up -d phpmyadmin`, removable via `docker compose --profile database-admin rm -sf phpmyadmin`).
- Preserved 100% of existing MySQL & RabbitMQ persistent volume data (`users=9`, `reservations=13`, `menu_items=30`, `food_orders=5`, `payments=3`, `notifications=22`, `outbox_events=21`) and removed obsolete `restaurant-*` containers/networks cleanly.
- Verified: `docker compose config --quiet` (PASS), `docker compose up -d --build` (3/3 healthy), `/actuator/health` = `UP`, non-root `uid=999(spring)`, phpMyAdmin profile up + Playwright `npm run test:all` (8/8 PASS) + profile removal back to 3 core containers, Maven `clean verify` (27/27 PASS), and headed Chromium check (PASS).

## Final Docker Architecture Refactor — 3 Containers & 3 Clickable Web Ports (Completed — 2026-12-29)
- Built and verified custom local-demo database image `restaurant-database:local` (`docker/database/Dockerfile`: official `mysql:8.0` OL9 + official `phpmyadmin:5.2.2` stage + Apache/PHP-FPM + `supervisor==4.2.5`, dual MySQL+phpMyAdmin healthcheck, clean SIGTERM shutdown, cookie auth, `AllowArbitraryServer=false`, no auto-root).
- Smoke-tested `restaurant-database:local` on an isolated throwaway volume first (healthy, HTTP 200 login, SQL persistence across stop/restart) before switching real volumes.
- Standardized `compose.yaml` (`name: restaurant-booking-system`) to strictly 3 containers with 3 clickable HTTP web ports (`restaurant-web` :8080, `restaurant-database` :8081, `restaurant-rabbitmq` :15672), keeping MySQL `:3306` & AMQP `:5672` internal-only (optional `compose.external-ports.yaml` for desktop clients).
- Synchronized Spring Boot config (`restaurant-database:3306`, `restaurant-rabbitmq:5672`), `.env.example`, CI, scripts, README, diagrams, Playwright tests, and `.agent/` docs.
- Verified: Maven `clean verify` (27/27 PASS with host 3307/5672 closed), Playwright `npm test` (10/10 PASS covering all 3 web UIs, phpMyAdmin DB browsing, RabbitMQ queues/exchanges/bindings, and full app flows), `docker compose restart` persistence (all 3 healthy, 100% data preserved), and opened all 3 web UIs in Windows browser.
