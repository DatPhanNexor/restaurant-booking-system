/**
 * Cinematic Automatic Homepage Slideshow — Restaurant Booking System
 *
 * Features:
 * - 6 distinct restaurant & dining-area photographs
 * - Automatic crossfade + subtle cinematic Ken Burns zoom every 5.5s
 * - Prev / Next buttons, slide dot indicators, Play / Pause toggle
 * - Touch swipe support + keyboard ArrowLeft / ArrowRight navigation
 * - Auto-pauses when hovering, focusing controls, or tab hidden; respects prefers-reduced-motion
 */
document.addEventListener("DOMContentLoaded", () => {
  const root = document.querySelector("[data-hero-slider]");
  if (!root) return;

  const slides = Array.from(root.querySelectorAll("[data-hero-slide]"));
  const dots = Array.from(root.querySelectorAll("[data-hero-dot]"));
  const prevBtn = root.querySelector("[data-hero-prev]");
  const nextBtn = root.querySelector("[data-hero-next]");
  const pauseBtn = root.querySelector("[data-hero-pause]");
  const captionEl = root.querySelector("[data-hero-caption]");
  const counterEl = root.querySelector("[data-hero-counter]");

  if (slides.length <= 1) return;

  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
  const intervalMs = Number(root.getAttribute("data-interval-ms") || 5500);

  let currentIndex = 0;
  let userPaused = reducedMotion.matches;
  let pointerPaused = false;
  let timerId = null;

  const syncPlayButton = () => {
    if (!pauseBtn) return;
    pauseBtn.setAttribute("aria-pressed", String(userPaused));
    const pauseLbl = pauseBtn.getAttribute("data-label-pause") || "Pause slideshow";
    const playLbl = pauseBtn.getAttribute("data-label-play") || "Play slideshow";
    pauseBtn.setAttribute("aria-label", userPaused ? playLbl : pauseLbl);
    pauseBtn.setAttribute("title", userPaused ? playLbl : pauseLbl);
    const icon = pauseBtn.querySelector("[data-pause-icon]");
    if (icon) {
      icon.textContent = userPaused ? "▶" : "❚❚";
    }
  };

  const goTo = (index) => {
    currentIndex = (index + slides.length) % slides.length;
    root.setAttribute("data-active-slide", String(currentIndex));

    slides.forEach((slide, idx) => {
      const active = idx === currentIndex;
      slide.classList.toggle("is-active", active);
      slide.setAttribute("aria-hidden", String(!active));
    });

    dots.forEach((dot, idx) => {
      const active = idx === currentIndex;
      dot.classList.toggle("is-active", active);
      dot.setAttribute("aria-selected", String(active));
    });

    const activeSlide = slides[currentIndex];
    if (captionEl && activeSlide) {
      captionEl.textContent = activeSlide.getAttribute("data-caption") || "";
    }
    if (counterEl) {
      counterEl.textContent = `${currentIndex + 1} / ${slides.length}`;
    }
  };

  const stopTimer = () => {
    if (timerId) {
      clearInterval(timerId);
      timerId = null;
    }
  };

  const startTimer = () => {
    stopTimer();
    if (userPaused || pointerPaused || document.hidden) return;
    timerId = setInterval(() => {
      goTo(currentIndex + 1);
    }, intervalMs);
  };

  if (prevBtn) {
    prevBtn.addEventListener("click", () => {
      goTo(currentIndex - 1);
      startTimer();
    });
  }

  if (nextBtn) {
    nextBtn.addEventListener("click", () => {
      goTo(currentIndex + 1);
      startTimer();
    });
  }

  dots.forEach((dot, idx) => {
    dot.addEventListener("click", () => {
      goTo(idx);
      startTimer();
    });
  });

  if (pauseBtn) {
    pauseBtn.addEventListener("click", () => {
      userPaused = !userPaused;
      syncPlayButton();
      if (userPaused) stopTimer();
      else startTimer();
    });
  }

  root.addEventListener("mouseenter", () => {
    pointerPaused = true;
    stopTimer();
  });
  root.addEventListener("mouseleave", () => {
    pointerPaused = false;
    startTimer();
  });
  root.addEventListener("focusin", () => {
    pointerPaused = true;
    stopTimer();
  });
  root.addEventListener("focusout", () => {
    pointerPaused = false;
    startTimer();
  });

  root.addEventListener("keydown", (e) => {
    if (e.key === "ArrowLeft") {
      e.preventDefault();
      goTo(currentIndex - 1);
      startTimer();
    } else if (e.key === "ArrowRight") {
      e.preventDefault();
      goTo(currentIndex + 1);
      startTimer();
    }
  });

  // Touch swipe support
  let touchStartX = null;
  root.addEventListener("touchstart", (e) => {
    if (e.touches && e.touches.length === 1) {
      touchStartX = e.touches[0].clientX;
    }
  }, { passive: true });
  root.addEventListener("touchend", (e) => {
    if (touchStartX === null || !e.changedTouches || e.changedTouches.length === 0) return;
    const dx = e.changedTouches[0].clientX - touchStartX;
    touchStartX = null;
    if (Math.abs(dx) > 40) {
      goTo(dx > 0 ? currentIndex - 1 : currentIndex + 1);
      startTimer();
    }
  }, { passive: true });

  document.addEventListener("visibilitychange", () => {
    if (document.hidden) stopTimer();
    else startTimer();
  });

  goTo(0);
  syncPlayButton();
  startTimer();
});
