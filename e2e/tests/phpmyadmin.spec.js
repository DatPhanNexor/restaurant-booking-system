// @ts-check
const { test, expect } = require('@playwright/test');

test.describe('Infrastructure Web UIs & Published Ports (8080, 8081, 15672)', () => {
  test('All three published Docker Desktop web ports return valid HTTP responses', async ({ request }) => {
    const appResp = await request.get('http://127.0.0.1:8080/actuator/health');
    expect(appResp.status()).toBe(200);
    const healthJson = await appResp.json();
    expect(healthJson.status).toBe('UP');

    const pmaResp = await request.get('http://127.0.0.1:8081/');
    expect(pmaResp.status()).toBe(200);
    expect(await pmaResp.text()).toContain('phpMyAdmin');

    const rmqResp = await request.get('http://127.0.0.1:15672/');
    expect(rmqResp.status()).toBe(200);
    expect(await rmqResp.text()).toContain('RabbitMQ');
  });

  test('phpMyAdmin (127.0.0.1:8081) authenticates with MySQL demo user and browses restaurant_booking_db', async ({ page }) => {
    const pmaUrl = process.env.PMA_URL || 'http://127.0.0.1:8081';
    const resp = await page.goto(pmaUrl);
    expect(resp && resp.status()).toBe(200);

    await expect(page.locator('#input_username')).toBeVisible();
    await page.locator('#input_username').fill('restaurant_app');
    await page.locator('#input_password').fill('restaurant_app_2026');
    await page.locator('#input_go').click();
    await page.waitForLoadState('networkidle');

    await expect(page.locator('body')).toContainText('restaurant_booking_db');
    await page.locator('#pma_navigation_tree').getByText('restaurant_booking_db').first().click();
    await page.waitForLoadState('networkidle');
    await expect(page.locator('body')).toContainText('reservations');
    await expect(page.locator('body')).toContainText('menu_items');
    await expect(page.locator('body')).toContainText('payments');
  });

  test('RabbitMQ Management (127.0.0.1:15672) authenticates and displays exchange, queues, and bindings', async ({ page }) => {
    const rmqUrl = process.env.RMQ_URL || 'http://127.0.0.1:15672';
    const resp = await page.goto(rmqUrl);
    expect(resp && resp.status()).toBe(200);

    await expect(page.locator('input[name="username"]')).toBeVisible();
    await page.locator('input[name="username"]').fill('restaurant_mq');
    await page.locator('input[name="password"]').fill('restaurant_mq_2026');
    await page.locator('input[type="submit"]').click();

    await expect(page.locator('a[href="#/queues"]').first()).toBeVisible({ timeout: 15_000 });

    // Check Queues
    await page.locator('a[href="#/queues"]').first().click();
    await expect(page.locator('body')).toContainText('restaurant.reservation.notification.queue', { timeout: 15_000 });
    await expect(page.locator('body')).toContainText('restaurant.reservation.notification.dlq');

    // Check Exchanges & Bindings
    await page.locator('a[href="#/exchanges"]').first().click();
    await expect(page.locator('body')).toContainText('restaurant.reservation.exchange', { timeout: 15_000 });
    await page.getByRole('link', { name: 'restaurant.reservation.exchange' }).first().click();
    await expect(page.locator('body')).toContainText('reservation.confirmed', { timeout: 15_000 });
    await expect(page.locator('body')).toContainText('order.placed');
    await expect(page.locator('body')).toContainText('payment.confirmed');
  });
});
