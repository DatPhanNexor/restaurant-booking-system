/**
 * Storefront Motion Controller powered by local GSAP 3.15.1 (excluded from /admin/**).
 * - Smooth non-blocking page-entrance choreography on navigation
 * - Fail-safe scroll reveals (transform-only: opacity remains 1 so content is NEVER hidden)
 * - Controlled 3D card perspective tilt on desktop fine-pointer devices only
 * - Disabled automatically under prefers-reduced-motion: reduce
 */
document.addEventListener("DOMContentLoaded", () => {
  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
  const finePointer = window.matchMedia("(hover: hover) and (pointer: fine)");
  if (reducedMotion.matches) {
    return;
  }

  const gsapLib = window.gsap;
  const ScrollTriggerLib = window.ScrollTrigger;

  if (gsapLib) {
    if (ScrollTriggerLib) {
      gsapLib.registerPlugin(ScrollTriggerLib);
    }

    // 1. Subtle cinematic entrance on <main> content (transform-only; zero click/form delay)
    const mainStage = document.querySelector("main [data-page-enter]");
    if (mainStage) {
      gsapLib.from(mainStage, {
        y: 12,
        duration: 0.48,
        ease: "power2.out",
        clearProps: "transform",
      });
    }

    // 2. Staggered hero content choreography
    const heroTargets = document.querySelectorAll("[data-hero-animate]");
    if (heroTargets.length > 0) {
      gsapLib.from(heroTargets, {
        y: 16,
        duration: 0.58,
        stagger: 0.08,
        ease: "power2.out",
        clearProps: "transform",
      });
    }

    // 3. Fail-safe scroll entrance for section headers & cards
    const revealNodes = Array.from(document.querySelectorAll("[data-reveal]"));
    revealNodes.forEach((node) => {
      const delayMs = Number(node.getAttribute("data-reveal-delay") || 0);
      if (ScrollTriggerLib) {
        gsapLib.fromTo(
          node,
          { y: 12 },
          {
            y: 0,
            duration: 0.5,
            delay: Math.min(delayMs / 1000, 0.25),
            ease: "power2.out",
            clearProps: "transform",
            scrollTrigger: {
              trigger: node,
              start: "top 95%",
              once: true,
            },
          }
        );
      }
    });

    // 4. Subtle cart / notification badge spring pulse
    const badges = document.querySelectorAll(".nav-badge");
    if (badges.length > 0) {
      gsapLib.fromTo(
        badges,
        { scale: 0.84 },
        { scale: 1, duration: 0.42, ease: "back.out(2)", clearProps: "transform" }
      );
    }
  }

  // 5. Controlled 3D Perspective Card Tilt (desktop mouse only)
  if (finePointer.matches) {
    const tiltCards = document.querySelectorAll(".card-hover[data-tilt]");
    tiltCards.forEach((card) => {
      let rafId = null;
      card.addEventListener("pointermove", (e) => {
        if (e.pointerType !== "mouse") return;
        const rect = card.getBoundingClientRect();
        const x = (e.clientX - rect.left) / rect.width - 0.5;
        const y = (e.clientY - rect.top) / rect.height - 0.5;
        if (rafId) cancelAnimationFrame(rafId);
        rafId = requestAnimationFrame(() => {
          const rotY = (x * 4.2).toFixed(2);
          const rotX = (-y * 4.2).toFixed(2);
          card.style.transform = `perspective(920px) rotateX(${rotX}deg) rotateY(${rotY}deg) translateY(-5px)`;
        });
      });
      card.addEventListener("pointerleave", () => {
        if (rafId) cancelAnimationFrame(rafId);
        card.style.transform = "";
      });
    });
  }
});
