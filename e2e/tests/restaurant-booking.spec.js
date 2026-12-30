// @ts-check
const fs = require('fs');
const path = require('path');
const { test, expect } = require('@playwright/test');

const QA_DIR = path.join(__dirname, '..', 'qa-screenshots');
fs.mkdirSync(QA_DIR, { recursive: true });

function futureDateIso(daysAhead) {
  const now = new Date();
  const future = new Date(now.getTime() + daysAhead * 24 * 60 * 60 * 1000);
  const year = future.getFullYear();
  const month = String(future.getMonth() + 1).padStart(2, '0');
  const day = String(future.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

async function loginAs(page, email, password) {
  await page.goto('/login');
  await page.locator('#email').fill(email);
  await page.locator('#password').fill(password);
  await page.getByTestId('login-submit').click();
  await expect(page.getByTestId('nav-logout')).toBeVisible();
}

async function logout(page) {
  const logoutBtn = page.getByTestId('nav-logout');
  if (await logoutBtn.isVisible()) {
    await logoutBtn.click();
    await expect(page).toHaveURL(/\/login\?logout/);
  }
}

async function assertAllImagesLoaded(page) {
  await page.evaluate(async () => {
    const imgs = Array.from(document.images);
    for (const img of imgs) {
      img.loading = 'eager';
      img.scrollIntoView();
    }
    window.scrollTo(0, 0);
  });
  await expect
    .poll(
      async () => {
        return await page.evaluate(() => {
          return Array.from(document.images)
            .filter((img) => !img.complete || img.naturalWidth === 0)
            .map((img) => img.getAttribute('src'));
        });
      },
      { message: 'Waiting for all page images to finish loading', timeout: 10_000, intervals: [200, 400, 600] }
    )
    .toEqual([]);
}

async function assertNoImageOverlapOnAbout(page, label) {
  const metrics = await page.evaluate(() => {
    const media = document.querySelector('[data-testid="about-media"]');
    const img = document.querySelector('[data-testid="about-image"]');
    const content = document.querySelector('[data-testid="about-content"]');
    const btn1 = document.querySelector('[data-testid="about-find-tables"]');
    const btn2 = document.querySelector('[data-testid="about-browse-menu"]');
    if (!media || !img || !content || !btn1 || !btn2) {
      return { missing: true };
    }
    const rMedia = media.getBoundingClientRect();
    const rImg = img.getBoundingClientRect();
    const rContent = content.getBoundingClientRect();
    const rBtn1 = btn1.getBoundingClientRect();
    const rBtn2 = btn2.getBoundingClientRect();

    const intersects = (a, b) =>
      Math.min(a.right, b.right) - Math.max(a.left, b.left) > 2 &&
      Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top) > 2;

    return {
      missing: false,
      horizontalOverflow: document.documentElement.scrollWidth - document.documentElement.clientWidth,
      imgEscapesMedia:
        rImg.left < rMedia.left - 2 ||
        rImg.right > rMedia.right + 2 ||
        rImg.top < rMedia.top - 2 ||
        rImg.bottom > rMedia.bottom + 2,
      mediaOverlapsContent: intersects(rMedia, rContent),
      imgOverlapsContent: intersects(rImg, rContent),
      imgOverlapsBtn1: intersects(rImg, rBtn1),
      imgOverlapsBtn2: intersects(rImg, rBtn2),
      imgLoaded: img.complete && img.naturalWidth > 0,
    };
  });

  expect(metrics.missing, `About elements missing at ${label}`).toBe(false);
  expect(metrics.imgLoaded, `About image failed to load at ${label}`).toBe(true);
  expect(metrics.horizontalOverflow, `Horizontal overflow at ${label}`).toBeLessThanOrEqual(1);
  expect(metrics.imgEscapesMedia, `Image escapes container at ${label}`).toBe(false);
  expect(metrics.mediaOverlapsContent, `Media overlaps text column at ${label}`).toBe(false);
  expect(metrics.imgOverlapsContent, `Image overlaps text column at ${label}`).toBe(false);
  expect(metrics.imgOverlapsBtn1, `Image overlaps primary button at ${label}`).toBe(false);
  expect(metrics.imgOverlapsBtn2, `Image overlaps secondary button at ${label}`).toBe(false);
}

test.describe('Restaurant Booking System — V5 Full Regression & Visual QA Suite', () => {
  const runSuffix = Date.now().toString().slice(-6);
  const dynamicEmail = `e2e.v5.${runSuffix}@example.com`;
  const dynamicPass = 'Guest@12345';
  const testDate = futureDateIso(7 + (Number(runSuffix) % 10));

  test('1. Homepage, Footer, Generic Identity, Zero Forbidden Text, Images & Console Cleanliness', async ({ page }) => {
    const consoleErrors = [];
    page.on('console', (msg) => {
      if (msg.type() === 'error') consoleErrors.push(msg.text());
    });
    page.on('pageerror', (err) => consoleErrors.push(err.message));

    await page.setViewportSize({ width: 1440, height: 900 });
    const resp = await page.goto('/');
    expect(resp && resp.status()).toBe(200);

    await expect(page).toHaveTitle(/Restaurant Booking System/);
    await expect(page.getByRole('heading', { level: 1 })).toContainText('Hệ thống đặt bàn nhà hàng');

    const bodyText = await page.locator('body').innerText();
    expect(bodyText).toContain('TP. Hồ Chí Minh');
    expect(bodyText).toContain('0000 000 000');
    expect(bodyText).toContain('contact@example.com');
    expect(bodyText).not.toMatch(/Lam Thủy|Lam Thuy|lamthuy|Tây Hồ|Ven Hồ|Hà Nội/i);
    expect(bodyText).not.toMatch(/Công\s*nghệ\s*phần\s*mềm|CNPM/i);

    // Footer must be compact, have NO hardcoded copyright year, and NO tech stack badges or course names
    const footer = page.getByTestId('site-footer');
    await expect(footer).toBeVisible();
    const footerText = await footer.innerText();
    expect(footerText).toContain('Restaurant Booking System');
    expect(footerText).not.toMatch(/Java 21|Spring Boot|RabbitMQ|Docker Compose|Công\s*nghệ\s*phần\s*mềm/i);
    const copyrightText = (await page.getByTestId('footer-copyright').innerText()).trim();
    expect(copyrightText).toBe('© Restaurant Booking System. Bảo lưu mọi quyền.');
    expect(copyrightText).not.toMatch(/\b20\d{2}\b/);

    await assertAllImagesLoaded(page);
    await page.screenshot({ path: path.join(QA_DIR, '01-home-light.png'), fullPage: true });
    await footer.scrollIntoViewIfNeeded();
    await footer.screenshot({ path: path.join(QA_DIR, '15-footer.png') });

    for (const route of ['/about', '/tables', '/menu', '/cart', '/login', '/register']) {
      const r = await page.request.get(route);
      expect(r.status(), `Route ${route} failed`).toBe(200);
    }
    expect(consoleErrors).toEqual([]);
  });

  test('2. About Page Image Overlap & Responsive Layout Verification Across All 7 Viewports', async ({ page }) => {
    const viewports = [
      { width: 390, height: 844 },
      { width: 768, height: 1024 },
      { width: 1024, height: 768 },
      { width: 1280, height: 800 },
      { width: 1366, height: 768 },
      { width: 1440, height: 900 },
      { width: 1920, height: 1080 },
    ];

    for (const vp of viewports) {
      await page.setViewportSize(vp);
      await page.goto('/about');
      await assertNoImageOverlapOnAbout(page, `${vp.width}x${vp.height}`);

      if (vp.width === 1440) {
        await page.screenshot({ path: path.join(QA_DIR, '04-about-desktop.png'), fullPage: true });
      }
      if (vp.width === 390) {
        await page.screenshot({ path: path.join(QA_DIR, '05-about-mobile.png'), fullPage: true });
      }
    }

    // Mobile drawer navigation works cleanly at 390x844
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/');
    const navToggle = page.locator('[data-nav-toggle]');
    await expect(navToggle).toBeVisible();
    await navToggle.click();
    await expect(page.locator('[data-nav-menu]')).toHaveClass(/is-open/);
  });

  test('3. VI / EN Internationalization, Menu Translation, Validation Translation & Reload Persistence', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/');
    await expect(page.locator('html')).toHaveAttribute('lang', 'vi');

    // Switch to English
    await page.getByTestId('lang-en').click();
    await expect(page.locator('html')).toHaveAttribute('lang', 'en');
    await expect(page.getByRole('heading', { level: 1 })).toContainText('Restaurant Booking System');
    await page.screenshot({ path: path.join(QA_DIR, '03-home-english.png'), fullPage: true });

    // Reload preserves English via cookie
    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('lang', 'en');
    await expect(page.getByTestId('nav-menu')).toHaveText('Menu');

    // Menu translates categories, dishes, and VND formatting without currency conversion
    await page.goto('/menu');
    await expect(page.getByTestId('menu-grid')).toContainText('Grilled Beef with Black Pepper Sauce');
    await expect(page.getByTestId('menu-grid')).toContainText('195,000 VND');
    await expect(page.getByTestId('menu-category-pills')).toContainText('Appetizers');

    // Form validation messages translate in English (bypass HTML5 required to trigger server Bean Validation)
    await page.goto('/register');
    await page.evaluate(() => document.querySelector('[data-testid="register-form"]')?.setAttribute('novalidate', 'true'));
    await page.locator('#email').fill('invalid-email');
    await page.getByTestId('register-submit').click();
    await expect(page.locator('main')).toContainText('Please enter a valid email address.');

    // Switch back to Vietnamese
    await page.getByTestId('lang-vi').click();
    await expect(page.locator('html')).toHaveAttribute('lang', 'vi');
  });

  test('4. Light / Dark / System Theme Switcher, Persistence & Reduced Motion Safety', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.emulateMedia({ colorScheme: 'light' });
    await page.goto('/');

    // Default mode is system -> resolves to light under light colorScheme
    await expect(page.locator('html')).toHaveAttribute('data-theme-mode', 'system');
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');

    // Switch explicitly to Dark mode and verify persistence across reload & navigation
    await page.getByTestId('theme-dark').click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await expect(page.locator('html')).toHaveAttribute('data-theme-mode', 'dark');
    await page.screenshot({ path: path.join(QA_DIR, '02-home-dark.png'), fullPage: true });

    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await page.goto('/menu');
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');

    // Switch to System mode and emulate OS dark -> light change
    await page.getByTestId('theme-system').click();
    await expect(page.locator('html')).toHaveAttribute('data-theme-mode', 'system');
    await page.emulateMedia({ colorScheme: 'dark' });
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await page.emulateMedia({ colorScheme: 'light' });
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'light');

    // Reduced motion keeps all content visible
    await page.emulateMedia({ reducedMotion: 'reduce' });
    await page.goto('/');
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  });

  test('5. Menu (30 Dishes / 6 Categories / All Images), Filter, Search & Detail Page', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.goto('/menu');
    await expect(page.getByTestId('menu-grid')).toBeVisible();

    const pills = page.locator('[data-testid="menu-category-pills"] a');
    expect(await pills.count()).toBeGreaterThanOrEqual(7);

    const cards = page.locator('[data-testid="menu-grid"] article');
    expect(await cards.count()).toBeGreaterThanOrEqual(30);
    await assertAllImagesLoaded(page);
    await page.screenshot({ path: path.join(QA_DIR, '06-menu.png'), fullPage: true });

    await pills.nth(1).click();
    await expect(page.getByTestId('menu-filter-summary')).toBeVisible();
    expect(await cards.count()).toBeGreaterThanOrEqual(5);

    await page.goto('/menu');
    await page.getByTestId('menu-search-input').fill('Cá hồi áp chảo');
    await page.getByTestId('menu-search-submit').click();
    await expect(page.getByTestId('menu-grid')).toContainText('Cá hồi áp chảo');

    await page.getByTestId('menu-search-input').fill('MonKhongTonTaiXYZ');
    await page.getByTestId('menu-search-submit').click();
    await expect(page.getByTestId('menu-empty-state')).toBeVisible();

    await page.goto('/menu');
    await page.locator('[data-testid^="menu-detail-"]').first().click();
    await expect(page.getByTestId('menu-detail-card')).toBeVisible();
    await expect(page.getByTestId('detail-add-to-cart')).toBeVisible();
  });

  test('6. Full Customer + Payment + Admin + RabbitMQ E2E Journey', async ({ page }) => {
    test.setTimeout(90_000);
    await page.setViewportSize({ width: 1440, height: 900 });

    // Registration & login
    await page.goto('/register');
    await page.locator('#fullName').fill('Khách hàng E2E');
    await page.locator('#email').fill(dynamicEmail);
    await page.locator('#phone').fill('0000009888');
    await page.locator('#password').fill(dynamicPass);
    await page.locator('#confirmPassword').fill(dynamicPass);
    await page.getByTestId('register-submit').click();
    await expect(page).toHaveURL(/\/login/);

    // Login screen must open with empty email/password inputs and zero demo email placeholder (fresh context)
    await page.goto('/login');
    await expect(page.locator('#email')).toHaveValue('');
    await expect(page.locator('#password')).toHaveValue('');
    expect(await page.locator('#email').getAttribute('placeholder')).toBeNull();
    await expect(page.locator('#email')).toHaveAttribute('autocomplete', 'email');
    await expect(page.locator('#password')).toHaveAttribute('autocomplete', 'current-password');
    await page.screenshot({ path: path.join(QA_DIR, '21-login-clean.png'), fullPage: false });

    await loginAs(page, dynamicEmail, dynamicPass);

    // Availability search & reservation
    await page.goto('/tables');
    await page.locator('#search-date').fill(testDate);
    await page.locator('#search-time').selectOption('18:00');
    await page.locator('#search-guests').fill('2');
    await page.getByTestId('availability-submit').click();
    await expect(page.getByTestId('tables-grid')).toBeVisible();
    await page.locator('[data-testid^="book-table-"]').first().click();

    await expect(page).toHaveURL(/\/reservations\/new/);
    await page.screenshot({ path: path.join(QA_DIR, '07-reservation-form.png'), fullPage: true });
    await page.getByTestId('input-note').fill('V3 E2E reservation + order + payment');
    await page.getByTestId('reservation-submit').click();

    await expect(page).toHaveURL(/\/reservations\/\d+\?created=true/);
    const reservationCode = (await page.getByTestId('reservation-code').textContent())?.trim() || '';
    expect(reservationCode).toMatch(/^RSV-/);

    // Add 2 dishes to cart, update qty, remove 1 dish, screenshot cart
    await page.goto('/menu');
    const firstAdd = page.locator('[data-testid^="add-to-cart-"]').nth(0);
    const secondAdd = page.locator('[data-testid^="add-to-cart-"]').nth(1);
    const firstItemId = (await firstAdd.getAttribute('data-testid'))?.replace('add-to-cart-', '') || '';
    const secondItemId = (await secondAdd.getAttribute('data-testid'))?.replace('add-to-cart-', '') || '';

    await firstAdd.click();
    await secondAdd.click();
    await page.goto('/cart');
    await expect(page.getByTestId('cart-container')).toBeVisible();

    const initialTotal = (await page.getByTestId('cart-total-amount').textContent())?.trim();
    await page.getByTestId(`cart-qty-${firstItemId}`).fill('2');
    await page.getByTestId(`cart-update-${firstItemId}`).click();
    expect((await page.getByTestId('cart-total-amount').textContent())?.trim()).not.toEqual(initialTotal);

    await page.getByTestId(`cart-remove-${secondItemId}`).click();
    await expect(page.locator(`tr[data-cart-item-id="${secondItemId}"]`)).toHaveCount(0);
    await page.screenshot({ path: path.join(QA_DIR, '08-cart.png'), fullPage: true });

    // Submit food order linked to reservation
    const resOptionVal = await page.locator('#reservationId option', { hasText: reservationCode }).getAttribute('value');
    await page.getByTestId('order-reservation-select').selectOption(resOptionVal);
    await page.getByTestId('order-note-input').fill('Ít cay');
    await page.getByTestId('submit-order-btn').click();

    await expect(page).toHaveURL(/\/orders\/\d+\?created=true/);
    const orderCode = (await page.getByTestId('order-code').textContent())?.trim() || '';
    expect(orderCode).toMatch(/^ORD-/);

    // Payment method selection (VNPay QR specs & Pay at Restaurant initiation)
    await page.getByTestId('order-pay-btn').click();
    await expect(page.getByTestId('payment-select-layout')).toBeVisible();
    await expect(page.getByTestId('vnpay-qr-specs')).toContainText('vnp_BankCode=VNPAYQR');
    await expect(page.getByTestId('vnpay-not-configured-notice')).toBeVisible();
    await expect(page.getByTestId('pay-vnpay-btn')).toBeDisabled();
    await page.screenshot({ path: path.join(QA_DIR, '09-payment-select.png'), fullPage: true });

    await page.getByTestId('pay-restaurant-btn').click();
    await expect(page.getByTestId('payment-result-card')).toBeVisible();
    const paymentRef = (await page.getByTestId('payment-ref').textContent())?.trim() || '';
    expect(paymentRef).toMatch(/^PAY/);
    await page.screenshot({ path: path.join(QA_DIR, '10-payment-result.png'), fullPage: true });

    // Payment history shows the created transaction
    await page.goto('/payments');
    await expect(page.locator(`tr[data-payment-ref="${paymentRef}"]`)).toBeVisible();

    // Customer history screenshot
    await page.goto('/reservations/history');
    await expect(page.locator(`tr[data-reservation-code="${reservationCode}"]`)).toBeVisible();
    await page.screenshot({ path: path.join(QA_DIR, '11-customer-history.png'), fullPage: true });

    // Invalid VNPay IPN rejected cleanly (RspCode 97)
    const badIpn = await page.request.get('/payments/vnpay/ipn?vnp_TxnRef=' + paymentRef + '&vnp_Amount=10000&vnp_ResponseCode=00&vnp_SecureHash=bad');
    expect(badIpn.status()).toBe(200);
    const badIpnJson = await badIpn.json();
    expect(badIpnJson.RspCode).toBe('97');

    // RabbitMQ notifications arrive asynchronously
    await expect
      .poll(
        async () => {
          await page.goto('/notifications');
          const txt = await page.locator('main').innerText();
          return txt.includes(reservationCode) && txt.includes(orderCode);
        },
        { timeout: 15_000, intervals: [500, 1000, 1500] }
      )
      .toBeTruthy();

    await logout(page);

    // Admin dashboard, orders & payments inspection
    await loginAs(page, 'admin@example.com', 'Admin@123');
    await page.goto('/admin');
    await expect(page.getByTestId('admin-kpi-grid')).toBeVisible();
    await page.screenshot({ path: path.join(QA_DIR, '12-admin-dashboard.png'), fullPage: true });

    await page.goto('/admin/orders');
    await expect(page.locator(`tr[data-admin-order-code="${orderCode}"]`)).toBeVisible();
    await page.getByTestId(`admin-order-confirm-${orderCode}`).click();
    await page.getByTestId(`admin-order-preparing-${orderCode}`).click();
    await page.screenshot({ path: path.join(QA_DIR, '13-admin-orders.png'), fullPage: true });

    await page.goto('/admin/payments');
    await expect(page.locator(`tr[data-admin-payment-ref="${paymentRef}"]`)).toBeVisible();
    await page.screenshot({ path: path.join(QA_DIR, '14-admin-payments.png'), fullPage: true });
    await logout(page);

    // Customer cannot cancel reservation while food is preparing
    await loginAs(page, dynamicEmail, dynamicPass);
    await page.goto('/reservations/history');
    await page.getByTestId(`cancel-${reservationCode}`).click();
    await expect(page.getByTestId('alert-error')).toContainText('đang chế biến');
    await logout(page);
  });

  test('7. Security RBAC (403 on Admin & Payments), Invalid Reservation & Unavailable Food Guard', async ({ page }) => {
    await loginAs(page, 'customer@example.com', 'Customer@123');

    // Invalid guest capacity rejected
    await page.goto('/reservations/new');
    const t01Val = await page.locator('#diningTableId option', { hasText: 'TABLE-01' }).getAttribute('value');
    await page.getByTestId('input-table').selectOption(t01Val);
    await page.getByTestId('input-date').fill(testDate);
    await page.getByTestId('input-time').selectOption('11:00');
    await page.locator('#guestCount').evaluate((el) => el.removeAttribute('max'));
    await page.getByTestId('input-guests').fill('9');
    await page.getByTestId('reservation-submit').click();
    await expect(page.getByTestId('alert-error')).toContainText('tối đa 2 khách');

    // Customer blocked from /admin, /admin/menu, /admin/orders, /admin/payments (403)
    for (const adminPath of ['/admin', '/admin/menu', '/admin/orders', '/admin/payments']) {
      const r = await page.goto(adminPath);
      expect(r && r.status(), `Expected 403 for ${adminPath}`).toBe(403);
      await expect(page.getByTestId('error-403')).toBeVisible();
    }
    await logout(page);

    // Admin toggles menu item unavailable -> blocked -> restored
    await loginAs(page, 'admin@example.com', 'Admin@123');
    await page.goto('/admin/menu');
    const lastToggle = page.locator('[data-testid^="admin-toggle-dish-"]').last();
    const dishId = (await lastToggle.getAttribute('data-testid'))?.replace('admin-toggle-dish-', '') || '';
    await lastToggle.click();

    await page.goto(`/menu/${dishId}`);
    await expect(page.getByTestId('detail-add-to-cart')).toHaveCount(0);

    await page.goto('/admin/menu');
    await page.getByTestId(`admin-toggle-dish-${dishId}`).click();
    await logout(page);
  });

  test('8. Five Distinct 3D Scenes, Homepage Slideshow, Pause/Fallback/Reduced-Motion & Admin Guard', async ({ page, browser }) => {
    test.setTimeout(90_000);
    const pageErrors = [];
    page.on('pageerror', (err) => pageErrors.push(err.message));

    // 1. All 5 major public pages select their own distinct 3D scene & never block interaction
    await page.setViewportSize({ width: 1440, height: 900 });
    const sceneRoutes = [
      { route: '/', scene: 'home', shot: null },
      { route: '/menu', scene: 'menu', shot: '16-menu-3d.png' },
      { route: '/tables', scene: 'tables', shot: '17-tables-3d.png' },
      { route: '/about', scene: 'about', shot: '18-about-3d.png' },
      { route: '/cart', scene: 'cart', shot: '19-cart-3d.png' },
    ];

    for (const item of sceneRoutes) {
      await page.goto(item.route);
      const host = page.locator('[data-scene-host]');
      await expect(host).toHaveAttribute('data-page-scene', item.scene);
      await expect
        .poll(async () => await host.getAttribute('data-scene-state'), { timeout: 10_000 })
        .toMatch(/^(running|fallback)$/);
      const state = await host.getAttribute('data-scene-state');
      if (state === 'running') {
        await expect(page.getByTestId('page-3d-canvas')).toHaveAttribute('data-scene-name', item.scene);
      }
      if (item.shot) {
        await page.screenshot({ path: path.join(QA_DIR, item.shot), fullPage: false });
      }
    }

    // 2. Homepage 3D Pause / Play toggle + Cinematic 6-Photo Slideshow controls & auto-advance
    await page.goto('/');
    const homeHost = page.locator('[data-scene-host]');
    if ((await homeHost.getAttribute('data-scene-state')) === 'running') {
      const toggleBtn = page.getByTestId('scene-3d-toggle');
      await expect(toggleBtn).toBeVisible();
      await toggleBtn.click();
      await expect(toggleBtn).toHaveAttribute('aria-pressed', 'true');
      await expect(homeHost).toHaveAttribute('data-scene-state', 'paused');
      await toggleBtn.click();
      await expect(toggleBtn).toHaveAttribute('aria-pressed', 'false');
      await expect(homeHost).toHaveAttribute('data-scene-state', 'running');
    }

    const slider = page.getByTestId('hero-slideshow');
    await expect(slider).toBeVisible();
    await expect(slider).toHaveAttribute('data-active-slide', /^[0-5]$/);

    // Manual Dot, Next, Prev & Pause controls (explicitly anchor on slide 0 first because auto-advance may already have ticked)
    await page.getByTestId('hero-slider-dot-0').click();
    await expect(slider).toHaveAttribute('data-active-slide', '0');
    await page.getByTestId('hero-slider-next').click();
    await expect(slider).toHaveAttribute('data-active-slide', '1');
    await page.getByTestId('hero-slider-prev').click();
    await expect(slider).toHaveAttribute('data-active-slide', '0');
    await page.getByTestId('hero-slider-dot-3').click();
    await expect(slider).toHaveAttribute('data-active-slide', '3');

    const pauseSliderBtn = page.getByTestId('hero-slider-pause');
    await pauseSliderBtn.click();
    await expect(pauseSliderBtn).toHaveAttribute('aria-pressed', 'true');
    await pauseSliderBtn.click();
    await expect(pauseSliderBtn).toHaveAttribute('aria-pressed', 'false');

    // Move pointer and focus off slider & confirm automatic advance occurs
    await page.mouse.move(10, 10);
    await page.evaluate(() => {
      if (document.activeElement instanceof HTMLElement) {
        document.activeElement.blur();
      }
    });
    await expect(slider).toHaveAttribute('data-active-slide', '4', { timeout: 9000 });

    // 3. Mobile viewport (390x844) uses lightweight static mode with zero overflow
    await page.setViewportSize({ width: 390, height: 844 });
    await page.goto('/');
    await expect(homeHost).toHaveAttribute('data-scene-state', 'mobile-static');
    await expect(page.getByTestId('page-3d-canvas')).toHaveCount(0);
    const mobileOverflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth
    );
    expect(mobileOverflow).toBeLessThanOrEqual(1);
    await page.screenshot({ path: path.join(QA_DIR, '20-mobile-home.png'), fullPage: false });

    // 4. Reduced motion disables 3D canvas cleanly while preserving all content
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.emulateMedia({ reducedMotion: 'reduce' });
    await page.goto('/');
    await expect(homeHost).toHaveAttribute('data-scene-state', 'reduced-motion');
    await expect(page.getByTestId('page-3d-canvas')).toHaveCount(0);
    await expect(page.getByTestId('hero-book-btn')).toBeVisible();
    await page.emulateMedia({ reducedMotion: 'no-preference' });

    // 5. WebGL unavailable graceful fallback (isolated context overriding getContext)
    const fallbackCtx = await browser.newContext({ viewport: { width: 1440, height: 900 } });
    const fbPage = await fallbackCtx.newPage();
    const fbErrors = [];
    fbPage.on('pageerror', (err) => fbErrors.push(err.message));
    await fbPage.addInitScript(() => {
      const orig = HTMLCanvasElement.prototype.getContext;
      HTMLCanvasElement.prototype.getContext = function (type, ...args) {
        if (String(type).includes('webgl')) return null;
        return orig.call(this, type, ...args);
      };
    });
    await fbPage.goto('http://127.0.0.1:8080/');
    await expect(fbPage.locator('[data-scene-host]')).toHaveAttribute('data-scene-state', 'fallback');
    await expect(fbPage.getByTestId('page-3d-canvas')).toHaveCount(0);
    await expect(fbPage.getByTestId('hero-book-btn')).toBeVisible();
    expect(fbErrors).toEqual([]);
    await fallbackCtx.close();

    // 6. Admin pages render shared admin subnav and DO NOT load GSAP or Three.js
    await loginAs(page, 'admin@example.com', 'Admin@123');
    await page.goto('/admin');
    await expect(page.getByTestId('admin-subnav')).toBeVisible();
    await expect(page.locator('[data-scene-host]')).toHaveCount(0);
    const hasGsapOnAdmin = await page.evaluate(() => typeof window.gsap !== 'undefined');
    expect(hasGsapOnAdmin).toBe(false);
    await logout(page);

    expect(pageErrors).toEqual([]);
  });
});
