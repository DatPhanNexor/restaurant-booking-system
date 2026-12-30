---
description: Automated testing standards across Maven JUnit 5, MySQL concurrency, VNPay IPN, RabbitMQ, and Playwright E2E
---

# Testing Rules

- Never claim a test passed without executing the actual command and reading its real output.
- Maintain JUnit 5 + Spring Boot Test coverage for:
  - Reservation business rules, locking, cancellation deadline, and state machine.
  - Menu catalog, server-side `BigDecimal` food order totals, snapshots, idempotency keys, and cancellation guards.
  - VNPay v2.1.0 request URL building, HMAC-SHA512 signature verification, IPN rejection (invalid signature/amount/reference), IPN idempotency, no-downgrade of `PAID`, paid-order cancellation blocking, and `PaymentConfirmedEvent` consumer idempotency.
  - VI / EN locale switching, open-redirect protection, translated validation errors, RBAC, CSRF, and ownership checks.
- Verify concurrent booking conflict prevention against real MySQL 8.0 in Docker.
- Maintain Playwright E2E tests in `e2e/` (`npm test`, `npm run test:headed`, `npm run test:ui`, `npm run demo:headed`) covering geometric overlap detection across 7 viewports (390–1920 px), VI/EN, Light/Dark/System, reduced motion, payments, RBAC, RabbitMQ notifications, and phpMyAdmin.
