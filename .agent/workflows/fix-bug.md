---
description: Reproducible bug-fixing workflow with regression protection
---

# Fix Bug Workflow

1. Reproduce the failure via JUnit 5, MockMvc, or Playwright E2E test first.
2. Isolate the root cause in Service, Repository, SecurityConfig, or Template without adding workarounds.
3. Implement the minimal clean fix.
4. Confirm the new regression test passes alongside `.\mvnw.cmd -B clean verify`.
5. If UI or runtime infrastructure was affected, rebuild Docker and re-run `e2e` Playwright tests.
