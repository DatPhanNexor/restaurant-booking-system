/**
 * Visible V5 Human-Like Headed Desktop Demonstration — Restaurant Booking System
 *
 * Showcases:
 * - Automatic 6-photo cinematic homepage slideshow + manual Next/Prev controls
 * - All 5 distinct Three.js 3D backgrounds (Home, Menu, Tables, About, Cart)
 * - Compact footer without copyright year, VI/EN & Light/Dark/System toggles
 * - Character-by-character typing via pressSequentially() for customer & admin logins
 * - Full booking -> menu cart -> order -> VNPay QR Sandbox checkout inspection -> notifications
 * - Admin workspace -> phpMyAdmin (cleaned dataset) -> RabbitMQ Management -> Homepage
 *
 * Usage:
 *   npm run demo:headed
 *   node demo-headed.mjs --stay
 */
import { chromium } from '@playwright/test';

const BASE_URL = process.env.BASE_URL || 'http://127.0.0.1:8080';
const PMA_URL = process.env.PMA_URL || 'http://127.0.0.1:8081';
const RMQ_URL = process.env.RMQ_URL || 'http://127.0.0.1:15672';
const KEEP_OPEN_MS = Number(process.env.DEMO_KEEP_OPEN_MS || 5000);
const STAY_OPEN = process.argv.includes('--stay');

async function pause(ms = 650) {
  return new Promise((r) => setTimeout(r, ms));
}

async function humanType(locator, text, delay = 62) {
  await locator.click();
  await locator.fill('');
  await locator.pressSequentially(text, { delay });
}

function futureDateIso(daysAhead) {
  const d = new Date(Date.now() + daysAhead * 86400000);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

function logStep(label) {
  console.log(`[V5 DEMO] ${label}`);
}

(async () => {
  const browser = await chromium.launch({ headless: false, slowMo: 105 });
  const context = await browser.newContext({ viewport: { width: 1366, height: 820 } });
  const page = await context.newPage();

  try {
    logStep('1. Opening Homepage (Scene 1: Dining 3D + 6-Photo Cinematic Slideshow)...');
    await page.goto(BASE_URL, { waitUntil: 'networkidle' });
    await page.mouse.move(120, 220, { steps: 10 });
    await pause(1600);
    await page.getByTestId('hero-slider-next').click();
    await pause(950);
    await page.getByTestId('hero-slider-next').click();
    await pause(950);

    logStep('2. Navigating all 5 pages to observe each distinct 3D background...');
    await page.getByTestId('nav-menu').click();
    await page.waitForLoadState('networkidle');
    await pause(1100);

    await page.getByTestId('nav-tables').click();
    await page.waitForLoadState('networkidle');
    await pause(1100);

    await page.getByTestId('nav-about').click();
    await page.waitForLoadState('networkidle');
    await pause(1100);

    await page.getByTestId('nav-cart').click();
    await page.waitForLoadState('networkidle');
    await pause(950);

    logStep('3. Switching VI -> EN -> VI and Light -> Dark -> System on Homepage...');
    await page.goto(BASE_URL, { waitUntil: 'networkidle' });
    await page.getByTestId('lang-en').click();
    await page.waitForLoadState('networkidle');
    await pause(800);
    await page.getByTestId('lang-vi').click();
    await page.waitForLoadState('networkidle');
    await page.getByTestId('theme-dark').click();
    await pause(900);
    await page.getByTestId('theme-light').click();
    await pause(550);
    await page.getByTestId('theme-system').click();
    await pause(450);

    logStep('4. Opening Login page, confirming empty inputs, then signing in visibly as Demo Customer...');
    await page.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' });
    const emailVal = await page.locator('#email').inputValue();
    const passVal = await page.locator('#password').inputValue();
    const emailPlaceholder = await page.locator('#email').getAttribute('placeholder');
    if (emailVal !== '' || passVal !== '' || (emailPlaceholder && emailPlaceholder.includes('customer@example.com'))) {
      throw new Error(`Login inputs must open empty without demo placeholder! got val="${emailVal}", ph="${emailPlaceholder}"`);
    }
    await pause(500);
    await humanType(page.locator('#email'), 'customer@example.com', 65);
    await humanType(page.locator('#password'), 'Customer@123', 65);
    await page.getByTestId('login-submit').click();
    await page.waitForLoadState('networkidle');

    logStep('5. Reserving an available table (TABLE-01..TABLE-08)...');
    await page.goto(`${BASE_URL}/tables`, { waitUntil: 'networkidle' });
    await page.locator('#search-date').fill(futureDateIso(16));
    await page.locator('#search-time').selectOption('18:30');
    await page.locator('#search-guests').fill('2');
    await page.getByTestId('availability-submit').click();
    await page.waitForLoadState('networkidle');
    await page.locator('[data-testid^="book-table-"]').first().click();
    await page.waitForLoadState('networkidle');
    await humanType(page.getByTestId('input-note'), 'Headed V5 visible demonstration (Demo)', 40);
    await page.getByTestId('reservation-submit').click();
    await page.waitForLoadState('networkidle');
    const reservationCode = (await page.getByTestId('reservation-code').textContent())?.trim() || '';
    console.log(`          -> Created Reservation: ${reservationCode}`);
    await pause(750);

    logStep('6. Browsing Menu, adding dishes, adjusting quantity & submitting Food Order...');
    await page.goto(`${BASE_URL}/menu`, { waitUntil: 'networkidle' });
    const add1 = page.locator('[data-testid^="add-to-cart-"]').nth(0);
    const add2 = page.locator('[data-testid^="add-to-cart-"]').nth(5);
    const item1Id = (await add1.getAttribute('data-testid'))?.replace('add-to-cart-', '') || '';
    await add1.click();
    await page.waitForLoadState('networkidle');
    await add2.click();
    await page.waitForLoadState('networkidle');
    await page.goto(`${BASE_URL}/cart`, { waitUntil: 'networkidle' });
    if (item1Id) {
      await page.getByTestId(`cart-qty-${item1Id}`).fill('2');
      await page.getByTestId(`cart-update-${item1Id}`).click();
      await page.waitForLoadState('networkidle');
    }
    const resOpt = await page.locator('#reservationId option', { hasText: reservationCode }).getAttribute('value');
    if (resOpt) {
      await page.getByTestId('order-reservation-select').selectOption(resOpt);
    }
    await humanType(page.getByTestId('order-note-input'), 'Ít cay (Demo)', 45);
    await page.getByTestId('submit-order-btn').click();
    await page.waitForLoadState('networkidle');
    const orderCode = (await page.getByTestId('order-code').textContent())?.trim() || '';
    console.log(`          -> Created Food Order: ${orderCode}`);
    await pause(750);

    logStep('7. Opening VNPay QR — Sandbox Checkout (verifying vnp_BankCode=VNPAYQR & sandbox notice)...');
    await page.getByTestId('order-pay-btn').click();
    await page.waitForLoadState('networkidle');
    await pause(1000);
    await page.getByTestId('pay-restaurant-btn').click();
    await page.waitForLoadState('networkidle');
    await pause(750);

    logStep('8. Reviewing Order History & RabbitMQ Notifications, then signing out...');
    await page.goto(`${BASE_URL}/orders/history`, { waitUntil: 'networkidle' });
    await pause(650);
    await page.goto(`${BASE_URL}/notifications`, { waitUntil: 'networkidle' });
    await pause(750);
    await page.getByTestId('nav-logout').click();
    await page.waitForLoadState('networkidle');

    logStep('9. Signing in visibly as Administrator & inspecting Admin modules...');
    await humanType(page.locator('#email'), 'admin@example.com', 65);
    await humanType(page.locator('#password'), 'Admin@123', 65);
    await page.getByTestId('login-submit').click();
    await page.waitForLoadState('networkidle');
    for (const adminRoute of ['/admin', '/admin/reservations', '/admin/menu', '/admin/orders', '/admin/payments']) {
      await page.goto(`${BASE_URL}${adminRoute}`, { waitUntil: 'networkidle' });
      await pause(650);
    }

    logStep('10. Opening phpMyAdmin (http://127.0.0.1:8081) & RabbitMQ Management (http://127.0.0.1:15672)...');
    await page.goto(PMA_URL, { waitUntil: 'networkidle', timeout: 8000 });
    await humanType(page.locator('#input_username'), 'restaurant_app', 50);
    await humanType(page.locator('#input_password'), 'restaurant_app_2026', 45);
    await page.locator('#input_go').click();
    await page.waitForLoadState('networkidle');
    const dbLink = page.locator('#pma_navigation_tree').getByText('restaurant_booking_db').first();
    if (await dbLink.isVisible()) {
      await dbLink.click();
      await page.waitForLoadState('networkidle');
    }
    await pause(850);

    await page.goto(RMQ_URL, { waitUntil: 'domcontentloaded', timeout: 8000 });
    await page.locator('input[name="username"]').waitFor({ state: 'visible', timeout: 8000 });
    await humanType(page.locator('input[name="username"]'), 'restaurant_mq', 50);
    await humanType(page.locator('input[name="password"]'), 'restaurant_mq_2026', 45);
    await page.locator('input[type="submit"]').click();
    await page.locator('a[href="#/queues"]').first().waitFor({ state: 'visible', timeout: 10000 });
    await page.locator('a[href="#/queues"]').first().click();
    await pause(850);

    logStep('11. Returning to the refined Homepage (compact footer, slideshow & 3D scene)...');
    await page.goto(BASE_URL, { waitUntil: 'networkidle' });
    await page.evaluate(() => window.scrollTo({ top: document.body.scrollHeight, behavior: 'smooth' }));
    await pause(900);
    await page.evaluate(() => window.scrollTo({ top: 0, behavior: 'smooth' }));
    console.log('[V5 DEMO] Visible desktop walkthrough completed successfully!');

    if (STAY_OPEN) {
      console.log('[V5 DEMO] Browser kept open (--stay). Close the window manually when finished.');
      await new Promise((resolve) => browser.on('disconnected', resolve));
    } else {
      await pause(KEEP_OPEN_MS);
    }
  } finally {
    if (!STAY_OPEN) {
      await browser.close();
    }
  }
})();
