---
name: thymeleaf-ui-ux
description: Design and refine responsive sky-blue Thymeleaf views with Layout Dialect, WCAG contrast, and Vietnamese UX clarity.
---

# Thymeleaf UI/UX Skill

## Standards
1. Extend `layouts/base` (`layout:decorate="~{layouts/base}"`) on every page.
2. Reuse CSS design tokens in `src/main/resources/static/css/app.css` (`--color-primary: #1689D8`, `--color-sky: #62C6F5`, `--color-background: #F3FAFF`).
3. Include `th:action` on all POST forms so Spring Security automatically injects CSRF tokens.
4. Provide explicit `<label for="...">`, inline validation messages (`th:errors`), meaningful empty states, and `data-testid` attributes for E2E verification.
5. Verify desktop (`1280x720`) and mobile (`390x844`) layouts have zero horizontal overflow and zero broken images.
