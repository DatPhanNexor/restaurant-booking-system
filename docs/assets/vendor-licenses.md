# Local Frontend Vendor Dependencies & Animation Asset Licenses

All runtime JavaScript libraries and animation assets are bundled locally inside `src/main/resources/static/` so the application runs reliably offline inside Docker Compose and local IntelliJ IDEA environments without external CDN runtime dependencies.

## Pinned JavaScript Libraries

| Library | Version | Local Path | License | Usage Scope |
|---|---|---|---|---|
| **Three.js** (`three`) | `0.188.0` | `static/vendor/three/three.module.js`, `static/vendor/three/three.core.js` | MIT License (`static/vendor/three/LICENSE`) | Five distinct full-page 3D scenes (`scene-manager.js` + `page-scenes.js`) loaded strictly on `/`, `/menu`, `/tables`, `/about`, and `/cart`. Excluded from `/admin/**`. Auto-disabled on `<768px`, under `prefers-reduced-motion`, or when WebGL is unavailable. |
| **GSAP** (`gsap`) | `3.15.1` | `static/vendor/gsap/gsap.min.js`, `static/vendor/gsap/ScrollTrigger.min.js` | Standard Webflow/GSAP "No Charge" License (`https://gsap.com/standard-license/`) | Public & customer storefront motion (`ui-motion.js`) only. Excluded from `/admin/**`. |

## Original Local Feedback Animations & Slideshow Engine

| Asset | Local Path | Author / Provenance | License | Usage |
|---|---|---|---|---|
| Homepage Cinematic Slideshow | `static/js/animations/hero-slider.js` | Project-authored vanilla JS using 6 distinct local restaurant photos (`docs/assets/image-sources.md`) | Project internal asset | Homepage (`/`) 6-photo auto-advancing carousel with crossfade, Ken Burns zoom, swipe, keyboard & pause controls |
| Success Check Animation | `static/animations/success-check.svg` | Project-authored original inline-animated SVG | Project internal asset | Reservation, food-order, and payment confirmation banners |
| Empty Cart Illustration | `static/animations/empty-cart.svg` | Project-authored original lightweight SVG | Project internal asset | Empty food cart state (`/cart`) |
| Loading Spinner | `static/animations/loading-spinner.svg` | Project-authored original lightweight SVG | Project internal asset | Subtle async/submission feedback indicator |
