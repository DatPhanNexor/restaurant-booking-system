# ADR-005: Local-Only Three.js 5-Scene Engine, GSAP Motion, Slideshow & SVG Feedback

- **Status:** Accepted (Refined in V5)
- **Date:** 2026-12-29

## Context

The storefront requires a distinctive, cinematic 3D visual presence across the five primary public pages (`/`, `/menu`, `/tables`, `/about`, `/cart`), a 6-photo automatic homepage slideshow, and smooth UI transitions without migrating away from Spring MVC + Thymeleaf, without relying on unstable runtime CDN scripts, without hurting readability/accessibility, and without distracting administrators in `/admin/**`.

## Decision

1. **Three.js `0.188.0`** (MIT License, stored locally under `src/main/resources/static/vendor/three/`):
   - Uses a single shared renderer lifecycle (`static/js/animations/scene-manager.js`) loading **five distinct page scenes** (`static/js/animations/page-scenes.js`) strictly on `/`, `/menu`, `/tables` (`/availability`), `/about`, and `/cart`:
     - `home`: floating porcelain plate, glazed sky-blue rim, cutlery, frosted glass orbs.
     - `menu`: ceramic tasting bowl, chopsticks, floating culinary herbs, rising steam rings.
     - `tables`: bistro tables with glass tabletops and sunlit architectural shafts.
     - `about`: brushed champagne-gold & sky chef cloche dome with warm studio accents.
     - `cart`: calm minimal corner porcelain coasters, subtle crossed cutlery, slow glass droplets.
   - Adapts colors live to Light/Dark theme toggles, caps `devicePixelRatio` at `1.5`, auto-pauses when hidden (`visibilitychange`), disposes geometries/materials/renderer on `pagehide`, provides an accessible Pause/Play 3D toggle in the top utility bar (`scene-3d-toggle`), disables itself on narrow mobile screens (`< 768px`) and under `prefers-reduced-motion: reduce`, degrades cleanly to a static sky-blue ambient surface when WebGL is unavailable, and is completely excluded from `/admin/**`.
2. **Homepage 6-Photo Cinematic Slideshow** (`static/js/animations/hero-slider.js`):
   - Cycles 6 distinct local restaurant photographs every 5.5s with crossfade, subtle Ken Burns zoom, Prev/Next/Dot/Play-Pause controls, touch swipe, keyboard navigation, and hover/focus auto-pause.
3. **GSAP `3.15.1`** (Standard "No Charge" Webflow/GSAP License, stored locally under `src/main/resources/static/vendor/gsap/`):
   - Loaded only on customer/public storefront pages (**excluded on `/admin/**`**).
   - Drives smooth page/hero entrance, staggered card reveals, and cart badge pulse using fail-safe transforms (never hides critical content if JS is slow/disabled, and bypassed under `prefers-reduced-motion`).
4. **Original lightweight animated SVGs** (`src/main/resources/static/animations/`):
   - Used for reservation/order/payment confirmation badges, empty cart illustration, and subtle loading feedback with zero external runtime player dependencies.

## Consequences

- **Positive:** Zero CDN runtime dependencies (works offline in Docker/local labs); genuine interactive WebGL 3D depth tailored to each of the 5 public pages with strict performance, readability, and accessibility guardrails; fast, uncluttered `/admin/**` workspace.
- **Trade-offs:** Adds ~700 KB of locally versioned static vendor JS (fetched once and cached by browser HTTP caching across the 5 public pages).
