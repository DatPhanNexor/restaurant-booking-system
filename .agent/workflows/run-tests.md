---
description: Execute full automated Maven, MySQL concurrency, RabbitMQ, and Playwright test suites
---

# Run Tests Workflow

1. Run Maven unit and integration tests (Java 21):
   ```powershell
   $env:JAVA_HOME = "D:\Program Files\Java\jdk-21.0.12"
   $env:Path = "$env:JAVA_HOME\bin;$env:Path"
   .\mvnw.cmd -B clean verify
   ```
2. Verify Docker Compose runtime is healthy:
   ```powershell
   docker compose ps
   ```
3. Run Playwright E2E regression tests:
   ```powershell
   Push-Location e2e
   npm test
   Pop-Location
   ```
4. Run live MySQL concurrency test script:
   ```powershell
   .\.agent\scripts\test-mysql-concurrency.ps1
   ```
