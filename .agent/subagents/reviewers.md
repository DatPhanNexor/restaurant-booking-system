# Bounded Subagent Responsibilities

Delegate only focused, self-contained tasks to avoid redundant repository scans:

1. **Architecture & Security Reviewer**
   - Scope: `SecurityConfig`, `ReservationService`, `OutboxRelayService`, `ReservationNotificationListener`.
   - Output: Concise checklist confirming RBAC, CSRF, ownership enforcement, `PESSIMISTIC_WRITE` lock ordering, and outbox/DLQ correctness.
2. **Frontend & UX Reviewer**
   - Scope: `static/css/app.css`, `templates/layouts/base.html`, `templates/**`.
   - Output: Contrast check, sky-blue token consistency, mobile overflow check (`390x844`), broken-image audit, and Vietnamese copy check.
3. **QA & E2E Reviewer**
   - Scope: `src/test/**`, `e2e/tests/**`, `compose.yaml`.
   - Output: Verification of Maven test counts, Playwright test counts, real MySQL concurrency evidence, and RabbitMQ DLQ/idempotency evidence.
