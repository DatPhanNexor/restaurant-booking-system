---
name: test-driven-development
description: Apply disciplined red-green-refactor testing for backend business rules, concurrency, security, and messaging (inspired by addyosmani/agent-skills & anthropics/skills engineering practices).
---

# Test-Driven Development Skill

> Note: Project-specific TDD workflow aligned with clean software engineering practices.

## Procedure
1. Write a focused failing JUnit 5 or Playwright test capturing the exact rule (e.g., overlap rejection, 403 authorization boundary, idempotent redelivery).
2. Implement the minimal authoritative service/controller change needed to pass.
3. Run `.\mvnw.cmd -B test` (and MySQL/Playwright integration tests when touching DB locks, messaging, or UI).
4. Refactor only while tests remain green.
