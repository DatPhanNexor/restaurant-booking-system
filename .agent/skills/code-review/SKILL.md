---
name: code-review
description: Conduct structured security, concurrency, architecture, and UI quality reviews before accepting changes.
---

# Code Review Skill

## Review Dimensions
1. **Security:** Server-side identity derivation (`@AuthenticationPrincipal`), RBAC on `/admin/**`, ownership checks on `/reservations/{id}`, CSRF tokens on forms, zero secrets/PII in logs.
2. **Transactions & Concurrency:** `PESSIMISTIC_WRITE` lock acquired on `DiningTable` before overlap checks; no `HttpSession` in services; after-commit RabbitMQ dispatch.
3. **Domain Integrity:** Zero hotel/room leftovers; consistent confirmation policy across UI, service, diagrams, and tests.
4. **UI/UX:** Sky-blue palette consistency, Vietnamese UTF-8 accuracy, responsive mobile layout, accessible labels and status feedback.
