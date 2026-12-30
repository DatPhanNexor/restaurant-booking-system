/**
 * Core Theme Controller — Light / Dark / System with localStorage persistence,
 * live OS prefers-color-scheme synchronization, keyboard radiogroup support,
 * and custom event broadcast ('rbs:themechange') for 3D scene palette updates.
 */
(function () {
  const THEME_KEY = "rbs-theme";
  const systemDarkQuery = window.matchMedia("(prefers-color-scheme: dark)");

  const resolveTheme = (mode) => {
    if (mode === "light" || mode === "dark") {
      return mode;
    }
    return systemDarkQuery.matches ? "dark" : "light";
  };

  document.addEventListener("DOMContentLoaded", () => {
    const themeButtons = Array.from(document.querySelectorAll("[data-theme-choice]"));

    const applyTheme = (mode, persist = false) => {
      const safeMode = mode === "light" || mode === "dark" || mode === "system" ? mode : "system";
      const resolved = resolveTheme(safeMode);
      document.documentElement.setAttribute("data-theme", resolved);
      document.documentElement.setAttribute("data-theme-mode", safeMode);

      if (persist) {
        try {
          localStorage.setItem(THEME_KEY, safeMode);
        } catch (_) {
          // Ignore storage restrictions in private browsing
        }
      }

      themeButtons.forEach((btn) => {
        const active = btn.getAttribute("data-theme-choice") === safeMode;
        btn.setAttribute("aria-checked", String(active));
        btn.classList.toggle("is-active", active);
        btn.tabIndex = active ? 0 : -1;
      });

      window.dispatchEvent(
        new CustomEvent("rbs:themechange", { detail: { theme: resolved, mode: safeMode } })
      );
    };

    let savedMode = "system";
    try {
      savedMode = localStorage.getItem(THEME_KEY) || "system";
    } catch (_) {
      savedMode = "system";
    }
    applyTheme(savedMode, false);

    themeButtons.forEach((btn, idx) => {
      btn.addEventListener("click", () => {
        applyTheme(btn.getAttribute("data-theme-choice"), true);
      });
      btn.addEventListener("keydown", (event) => {
        if (event.key === "ArrowRight" || event.key === "ArrowLeft") {
          event.preventDefault();
          const delta = event.key === "ArrowRight" ? 1 : -1;
          const nextBtn = themeButtons[(idx + delta + themeButtons.length) % themeButtons.length];
          nextBtn.focus();
          applyTheme(nextBtn.getAttribute("data-theme-choice"), true);
        }
      });
    });

    const onSystemThemeChange = () => {
      const currentMode = document.documentElement.getAttribute("data-theme-mode") || "system";
      if (currentMode === "system") {
        applyTheme("system", false);
      }
    };
    if (typeof systemDarkQuery.addEventListener === "function") {
      systemDarkQuery.addEventListener("change", onSystemThemeChange);
    }
  });
})();
