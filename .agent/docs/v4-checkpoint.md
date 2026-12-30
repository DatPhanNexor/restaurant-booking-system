# V4 Implementation Checkpoint — Restaurant Booking System (COMPLETED)

- **Date:** 2026-12-29
- **Workspace:** `D:\Project\Ứng dụng\restaurant-booking-system`
- **Status:** ALL V4 Implementation & Verification Steps Completed (`PASS`; direct IntelliJ GUI launch `NOT RUN`, live Internet VNPay Sandbox merchant IPN `BLOCKED`).

## Completed Milestones
1. **Directory, YAML Profiles & Hygiene:** `docker/web/Dockerfile`, removed obsolete `.project`, expanded `.gitattributes`, consolidated YAML profiles (`application.yml`, `application-local.yml`, `application-docker.yml`, `application-test.yml`).
2. **Spring Modulith 2.0.10:** 11 verified modules (`ModularityTests` 2/2 + generated `docs/architecture/modulith/` + isolated `@ApplicationModuleTest` `DiningTableModuleTest`), `.\mvnw.cmd -B clean verify` **30/30 PASS**.
3. **3D Hero, GSAP & Modular Frontend:** Local offline `three@0.188.0` (homepage `/` only, Light/Dark reactive, Pause/Play toggle, WebGL/mobile/reduced-motion fallbacks), local `gsap@3.15.1` (excluded on `/admin/**`), original SVG feedback animations, shared `admin-nav.html` fragment.
4. **Mode B (Local `local` profile) & Mode A (3-Container Docker):** Mode B verified (`UP`/`200`), Mode A rebuilt cleanly with strictly 3 healthy containers (`restaurant-web` :8080, `restaurant-database` :8081, `restaurant-rabbitmq` :15672) and 100% preserved MySQL & RabbitMQ volumes.
5. **QA & Live Demo:** MySQL concurrency check **PASS** (1 `302` + 1 `409`), Playwright regression **11/11 PASS**, fresh QA screenshots visually inspected, full 37-step human-like visible headed demo **PASS** (`DEMO_37_EXIT=0`).
6. **Documentation & ADRs:** 5 ADRs (`docs/adr/ADR-001`..`ADR-005`), updated `README.md`, `.github/workflows/ci-cd.yml`, `docs/assets/vendor-licenses.md`, and `.agent/docs/final-verification.md`.
