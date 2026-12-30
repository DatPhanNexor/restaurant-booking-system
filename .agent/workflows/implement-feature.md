---
description: Standard workflow for implementing a new feature safely
---

# Implement Feature Workflow

1. Read `.agent/rules/spring-architecture.md` and `.agent/docs/architecture-decisions.md`.
2. Define or update DTO validation, Service business rules, and Repository queries first.
3. Add or update JUnit 5 / MockMvc tests in `src/test/java/com/restaurant/booking/`.
4. Update Thymeleaf templates extending `layouts/base` using tokens from `static/css/app.css`.
5. Run `$env:JAVA_HOME = 'D:\Program Files\Java\jdk-21.0.12'; .\mvnw.cmd -B clean verify`.
6. Rebuild and verify against Docker Compose (`docker compose up -d --build`) and run `e2e` Playwright tests.
