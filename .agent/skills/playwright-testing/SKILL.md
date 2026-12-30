---
name: playwright-testing
description: Run and maintain Playwright E2E regression tests and Playwright MCP local UI verification (inspired by microsoft/playwright-mcp and lackeyjb/playwright-skill conventions).
---

# Playwright Testing Skill

> Note: Project-adapted skill informed by official `@playwright/test` and `microsoft/playwright-mcp` practices (custom project implementation, not an unmodified upstream copy).

## Workflow
1. Ensure the local stack is healthy at `http://127.0.0.1:8080`.
2. Run headless regression tests: `Push-Location e2e; npm test; Pop-Location`.
3. Use headed/debug mode when diagnosing failures: `Push-Location e2e; npm run test:headed; Pop-Location`.
4. Use semantic locators (`getByRole`, `getByLabel`, `getByTestId`) and `expect.poll()` for asynchronous RabbitMQ notification checks; never use fixed sleeps.
5. Inspect traces and screenshots under `e2e/test-results/` and `e2e/playwright-report/`.
