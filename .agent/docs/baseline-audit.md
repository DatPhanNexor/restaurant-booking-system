# Baseline Audit — Room Booking System -> Restaurant Booking System

- **Audit Date:** 2026-12-29
- **Workspace Path:** `D:\Project\Ứng dụng\restaurant-booking-system` (target folder name already active)
- **Git Branch / HEAD:** `main` @ `1e7e229` (`Fix GitHub Actions workflow indentation`), clean working tree
- **Host Tooling Verified:**
  - JDK 21 available at `D:\Program Files\Java\jdk-21.0.12` (also symlinked at `C:\Program Files\Java\latest\jdk-21`); default `JAVA_HOME` is Temurin JDK 17.0.20.
  - Docker CLI `29.6.2`, Docker Compose `v5.3.1` (installed at `C:\Users\Admin\AppData\Local\Programs\DockerDesktop`; daemon initially stopped).
  - Node.js `v24.18.0`, npm `11.16.0`.
  - Maven Wrapper `3.3.4` (`apache-maven-3.9.15`).

## Existing Project Inventory

| Area | Current State |
|---|---|
| Maven Coordinates | `com.hotel:room-booking-system:0.0.1-SNAPSHOT`, Spring Boot `4.0.6`, `<java.version>17</java.version>` |
| Package & Entrypoint | `com.hotel.room_booking_system.RoomBookingSystemApplication` |
| Modules | `about`, `auth`, `booking`, `checkout` (empty), `config`, `payment` (VNPay/MoMo), `promotion`, `review`, `room`, `user` |
| Database | MySQL 8.0 in `docker-compose.yml` (`hotel_db` on `127.0.0.1:3307`), plus PostgreSQL driver for Render (`application-render.properties`), H2 for tests |
| Legacy SQL | `src/main/resources/database/Schema.sql`, `Seed.sql` (hotel Vietnamese tables, disabled via `spring.sql.init.mode=never`) |
| Frontend | 20 Thymeleaf templates + 19 CSS + 11 JS + hotel images in `src/main/resources/static/image/` |
| Messaging / E2E / Agent | None (no RabbitMQ/Spring AMQP, no Playwright, no `.agent/`) |
| Automated Tests | Only `RoomBookingSystemApplicationTests.contextLoads()` |

## Verified Baseline Defects & Risks

1. **Client-trusted pricing & missing domain rules:** `BookingService.createBooking()` accepts `request.getTotalPrice()` directly, performs no overlap check, and lacks locking for concurrent reservations.
2. **Hardcoded default IDs:** `Booking` initializes `userId = 1L` and `promoId = 1L` to avoid NOT NULL DB errors.
3. **Web session coupling in service layer:** `BookingService` retrieves `HttpSession` through `RequestContextHolder` instead of receiving authenticated identity from the web boundary.
4. **Incomplete security:** `spring-boot-starter-security` is commented out in `pom.xml`; authentication uses manual `HttpSession` (`USER_LOGIN`) + `AuthInterceptor`, with no RBAC (`CUSTOMER`/`ADMIN`), no CSRF protection, and no ownership verification on bookings.
5. **Inconsistent naming & duplicate entities:** Lowercase Java class names (`user`, `userrepository`, `usercontroller`, `registerController`, `aboutController`) and competing user entities (`auth.entity.user` vs `user.entity.NguoiDung`).
6. **Runtime & build mismatch:** `pom.xml` uses Java 17 while `Dockerfile` and CI use Java 21; `docker-compose.yml` only starts MySQL without the Spring Boot app or RabbitMQ.
7. **Broken CI YAML:** `.github/workflows/ci-cd.yml` has invalid top-level YAML indentation (`on:`, `permissions:`, `concurrency:`, `jobs:` sub-keys unindented) and references `room-booking-system` and Render deployment hooks.
8. **Hotel-specific domain artifacts:** Entities, tables, templates, images, CSS, and docs are tailored to hotel rooms rather than restaurant dining tables and time-slot reservations.

## Migration Decision

- Retain Spring Boot `4.0.6` modular monolith, standardize on **Java 21 LTS** across `pom.xml`, `Dockerfile`, and CI.
- Migrate package root to `com.restaurant.booking` and artifact ID to `restaurant-booking-system`.
- Enable **Spring Security** (form login, BCrypt password encoding, CSRF, RBAC for `CUSTOMER` and `ADMIN`), **Spring AMQP / RabbitMQ** (outbox-backed async notification with retries + DLQ + idempotent consumer), **MySQL 8.0** (with pessimistic row locking on `DiningTable` for concurrent booking safety), **Playwright Test** (`e2e/`), and a redesigned **sky-blue Thymeleaf UI**.
- Remove obsolete hotel modules (`room`, `payment`, `promotion`, `checkout`, duplicate `NguoiDung`, Render-specific Postgres config) while preserving clean Git history.
