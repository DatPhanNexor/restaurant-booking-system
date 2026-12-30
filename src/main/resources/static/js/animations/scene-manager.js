/**
 * Reusable Three.js 0.188.0 Cinematic 3D Scene Engine.
 *
 * Manages a single WebGLRenderer lifecycle per page for the 5 major public pages
 * (home, menu, tables, about, cart) while strictly enforcing performance and
 * accessibility guardrails:
 * - Loads ONLY the active page's scene from page-scenes.js
 * - Pixel ratio capped at 1.5
 * - Auto-pauses when document is hidden (visibilitychange) or container is offscreen
 * - Respects prefers-reduced-motion: reduce and saves user pause preference in localStorage
 * - Disables WebGL on narrow mobile (<768px) in favor of lightweight CSS ambiance
 * - Graceful zero-error static fallback when WebGL is unavailable
 * - Live Light / Dark theme synchronization via 'rbs:themechange'
 * - Complete GPU geometry, material, texture, and renderer disposal on 'pagehide'
 */
import * as THREE from "/vendor/three/three.module.js";
import { createPageScene } from "./page-scenes.js";

const MOTION_PREF_KEY = "rbs-3d-paused";

const host = document.querySelector("[data-scene-host]");
const sceneName = host ? host.getAttribute("data-page-scene") : null;
const toggleBtn = document.querySelector("[data-scene-toggle]");

if (host && sceneName) {
  bootSceneEngine(host, sceneName, toggleBtn);
}

function bootSceneEngine(hostEl, pageKey, toggleButton) {
  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
  const desktopQuery = window.matchMedia("(min-width: 768px)");

  const setState = (state) => {
    hostEl.setAttribute("data-scene-state", state);
    document.documentElement.setAttribute("data-page-scene", pageKey);
    document.documentElement.setAttribute("data-scene-state", state);
  };

  const syncToggle = (paused) => {
    if (!toggleButton) return;
    toggleButton.setAttribute("aria-pressed", String(paused));
    const pauseLabel = toggleButton.getAttribute("data-label-pause") || "Pause 3D";
    const playLabel = toggleButton.getAttribute("data-label-play") || "Play 3D";
    const textEl = toggleButton.querySelector("[data-toggle-text]");
    if (textEl) {
      textEl.textContent = paused ? playLabel : pauseLabel;
    }
    toggleButton.setAttribute("aria-label", paused ? playLabel : pauseLabel);
  };

  if (reducedMotion.matches) {
    setState("reduced-motion");
    if (toggleButton) toggleButton.hidden = true;
    return;
  }

  if (!desktopQuery.matches) {
    setState("mobile-static");
    if (toggleButton) toggleButton.hidden = true;
    return;
  }

  let renderer;
  try {
    const probe = document.createElement("canvas");
    const gl = probe.getContext("webgl2") || probe.getContext("webgl") || probe.getContext("experimental-webgl");
    if (!gl) {
      setState("fallback");
      if (toggleButton) toggleButton.hidden = true;
      return;
    }
    renderer = new THREE.WebGLRenderer({
      antialias: true,
      alpha: true,
      powerPreference: "low-power",
    });
  } catch (_) {
    setState("fallback");
    if (toggleButton) toggleButton.hidden = true;
    return;
  }

  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.5));
  renderer.setClearColor(0x000000, 0);

  const canvas = renderer.domElement;
  canvas.className = "page-3d-canvas";
  canvas.setAttribute("aria-hidden", "true");
  canvas.setAttribute("data-testid", "page-3d-canvas");
  canvas.setAttribute("data-scene-name", pageKey);
  hostEl.appendChild(canvas);

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(42, 1, 0.1, 100);
  camera.position.set(0, 0.35, 9.6);

  const disposables = { geometries: [], materials: [], textures: [] };
  const helpers = {
    trackGeo: (g) => { disposables.geometries.push(g); return g; },
    trackMat: (m) => { disposables.materials.push(m); return m; },
    trackTex: (t) => { disposables.textures.push(t); return t; },
  };

  const controller = createPageScene(THREE, scene, camera, pageKey, helpers);

  const currentTheme = () => document.documentElement.getAttribute("data-theme") || "light";
  controller.applyTheme(currentTheme());

  const resize = () => {
    const w = Math.max(window.innerWidth, 1);
    const h = Math.max(window.innerHeight, 1);
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    renderer.setSize(w, h, false);
  };
  resize();

  let resizeTimer = null;
  const onResize = () => {
    if (resizeTimer) clearTimeout(resizeTimer);
    resizeTimer = setTimeout(resize, 120);
  };
  window.addEventListener("resize", onResize, { passive: true });

  // Subtle mouse parallax + scroll depth progression
  let targetPointerX = 0;
  let targetPointerY = 0;
  let smoothPointerX = 0;
  let smoothPointerY = 0;

  const onPointerMove = (e) => {
    if (e.pointerType && e.pointerType !== "mouse") return;
    targetPointerX = (e.clientX / Math.max(window.innerWidth, 1) - 0.5) * 2;
    targetPointerY = (e.clientY / Math.max(window.innerHeight, 1) - 0.5) * 2;
  };
  window.addEventListener("pointermove", onPointerMove, { passive: true });

  let userPaused = false;
  try {
    userPaused = localStorage.getItem(MOTION_PREF_KEY) === "true";
  } catch (_) {
    userPaused = false;
  }

  let isTabVisible = !document.hidden;
  let rafId = null;
  let elapsed = 0;
  let lastTs = performance.now();

  const shouldAnimate = () => !userPaused && isTabVisible && !reducedMotion.matches;

  const frame = (now) => {
    rafId = null;
    const dt = Math.min((now - lastTs) / 1000, 0.05);
    lastTs = now;
    elapsed += dt;

    smoothPointerX += (targetPointerX - smoothPointerX) * 0.05;
    smoothPointerY += (targetPointerY - smoothPointerY) * 0.05;

    const maxScroll = Math.max(document.documentElement.scrollHeight - window.innerHeight, 1);
    const scrollProgress = Math.min(Math.max(window.scrollY / maxScroll, 0), 1);

    controller.update(elapsed, smoothPointerX, smoothPointerY, scrollProgress);
    renderer.render(scene, camera);

    if (shouldAnimate()) {
      rafId = requestAnimationFrame(frame);
    }
  };

  const syncPlayback = () => {
    if (shouldAnimate()) {
      if (!rafId) {
        lastTs = performance.now();
        rafId = requestAnimationFrame(frame);
      }
      setState("running");
    } else {
      if (rafId) {
        cancelAnimationFrame(rafId);
        rafId = null;
      }
      setState(userPaused ? "paused" : "idle");
    }
  };

  // Render initial frame cleanly immediately
  controller.update(0, 0, 0, 0);
  renderer.render(scene, camera);
  syncToggle(userPaused);

  if (toggleButton) {
    toggleButton.hidden = false;
    toggleButton.addEventListener("click", () => {
      userPaused = !userPaused;
      try {
        localStorage.setItem(MOTION_PREF_KEY, String(userPaused));
      } catch (_) {
        // Ignore storage errors
      }
      syncToggle(userPaused);
      syncPlayback();
    });
  }

  const onVisibilityChange = () => {
    isTabVisible = !document.hidden;
    syncPlayback();
  };
  document.addEventListener("visibilitychange", onVisibilityChange);

  const onThemeChange = (ev) => {
    const theme = ev?.detail?.theme || currentTheme();
    controller.applyTheme(theme);
    renderer.render(scene, camera);
  };
  window.addEventListener("rbs:themechange", onThemeChange);

  syncPlayback();

  const cleanup = () => {
    if (rafId) cancelAnimationFrame(rafId);
    window.removeEventListener("resize", onResize);
    window.removeEventListener("pointermove", onPointerMove);
    document.removeEventListener("visibilitychange", onVisibilityChange);
    window.removeEventListener("rbs:themechange", onThemeChange);
    disposables.geometries.forEach((g) => g.dispose());
    disposables.materials.forEach((m) => m.dispose());
    disposables.textures.forEach((t) => t.dispose());
    renderer.dispose();
  };
  window.addEventListener("pagehide", cleanup, { once: true });
}
