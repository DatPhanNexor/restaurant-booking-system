---
description: Sky-blue Light/Dark/System Thymeleaf UI/UX, i18n, 3D motion, responsive layout, and asset standards
---

# Frontend Design Rules

- Use one shared Thymeleaf layout (`templates/layouts/base.html`) with reusable fragments (`header.html`, `footer.html`, `alerts.html`) and zero business logic inside templates.
- Support both Light (`:root`) and Dark (`[data-theme="dark"]`) tokens in `static/css/app.css` with a 3-mode header switcher (`Light / Dark / System`, persisted in `localStorage`, applied pre-paint to prevent FOUC). Never use `filter: invert()` for dark mode.
- Support full VI / EN localization via `src/main/resources/i18n/messages*.properties` and `LocaleSwitchController` (`/locale?lang=vi|en&returnUrl=...` with strict relative-path open-redirect validation). Keep currency in VND without currency conversion.
- Always use `minmax(0, 1fr)` on CSS Grid columns and dedicated `.about-layout` / `.split-feature-layout` classes (`min-width: 0`, `max-width: 100%`) so images never overflow or overlap text/buttons across 390, 768, 1024, 1280, 1366, 1440, and 1920 px widths.
- Keep 3D effects lightweight (CSS transforms/perspective, IntersectionObserver fail-safe scroll reveal, desktop-only pointer tilt), strictly respecting `prefers-reduced-motion: reduce`.
- Use generic project naming (`Restaurant Booking System` / `Hệ thống đặt bàn nhà hàng`), neutral plate-fork-spoon icon, and demo contact details (`TP. Hồ Chí Minh`, `0000 000 000`, `contact@example.com`). Never show invented restaurant brands, course names, or tech-stack badges in the public UI/footer.
- Store all images locally under `static/images/{restaurant,dining-areas,menu,placeholders}/` with full source/license attribution in `docs/assets/image-sources.md`.
