---
description: Structured code review workflow for security, concurrency, architecture, and UI
---

# Review Code Workflow

1. Inspect `git status` and `git diff` to ensure all changes stay inside the workspace.
2. Audit security: BCrypt hashing, CSRF on forms, RBAC on `/admin/**`, ownership checks on `/reservations/{id}`, server-side `userId`.
3. Audit transactions: `Isolation.READ_COMMITTED` + `PESSIMISTIC_WRITE` on `DiningTable`, after-commit outbox dispatch.
4. Audit RabbitMQ: idempotent consumer (`event_id` unique), finite retry + DLQ, zero PII in payload/logs.
5. Audit frontend: Vietnamese UTF-8, sky-blue palette, mobile viewport responsiveness, zero broken images or hotel terms.
