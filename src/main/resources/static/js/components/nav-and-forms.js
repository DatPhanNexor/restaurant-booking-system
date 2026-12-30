/**
 * Navigation drawer, form double-submit protection, and dining-table guest capacity hints.
 */
document.addEventListener("DOMContentLoaded", () => {
  // 1. Mobile Navigation Drawer Toggle
  const toggleBtn = document.querySelector("[data-nav-toggle]");
  const navMenu = document.querySelector("[data-nav-menu]");
  if (toggleBtn && navMenu) {
    toggleBtn.addEventListener("click", () => {
      const expanded = navMenu.classList.toggle("is-open");
      toggleBtn.setAttribute("aria-expanded", String(expanded));
    });
  }

  // 2. Double-Submission Guard & Loading Indicator (never delays form submit)
  document.querySelectorAll("form[data-loading-submit]").forEach((form) => {
    form.addEventListener("submit", () => {
      const submitBtn = form.querySelector("button[type='submit']");
      if (submitBtn && !submitBtn.disabled) {
        submitBtn.disabled = true;
        submitBtn.classList.add("is-loading");
        const loadingText = submitBtn.getAttribute("data-loading-text");
        if (loadingText) {
          submitBtn.textContent = loadingText;
        }
      }
    });
  });

  // 3. Dining Table Guest Capacity Hint
  const tableSelect = document.querySelector("[data-table-select]");
  const capacityHint = document.querySelector("[data-capacity-hint]");
  const guestInput = document.querySelector("[data-guest-input]");
  if (tableSelect && capacityHint) {
    const isEn = (document.documentElement.lang || "vi").toLowerCase().startsWith("en");
    const syncHint = () => {
      const option = tableSelect.options[tableSelect.selectedIndex];
      const maxCap = option ? option.getAttribute("data-capacity") : null;
      if (maxCap) {
        capacityHint.textContent = isEn
          ? `Maximum capacity of selected table: ${maxCap} guests.`
          : `Sức chứa tối đa của bàn đã chọn: ${maxCap} khách.`;
        if (guestInput) {
          guestInput.setAttribute("max", maxCap);
        }
      } else {
        capacityHint.textContent = isEn
          ? "Select a table to check its maximum seating capacity."
          : "Chọn bàn để xem sức chứa tối đa phù hợp.";
      }
    };
    tableSelect.addEventListener("change", syncHint);
    syncHint();
  }
});
