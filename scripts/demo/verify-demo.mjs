import { createRequire } from 'node:module';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
const require = createRequire(new URL('../../IkalMgmtSPA/package.json', import.meta.url));
const { chromium } = require('@playwright/test');
const host = process.env.DEMO_HOST ?? '127.0.0.1';
const api = `http://${host}:8180`;
const browser = await chromium.launch({ headless: true,
  ...(process.env.DEMO_BROWSER_CHANNEL ? { channel: process.env.DEMO_BROWSER_CHANNEL } : {}) });
try {
  for (const locale of (process.env.DEMO_API_ONLY ? [] : ['en', 'ar'])) {
    const context = await browser.newContext({ locale });
    const page = await context.newPage();
    const errors = [];
    page.on('pageerror', error => errors.push(error.message));
    await page.goto(`http://${host}:6102/auth/login`);
    await page.locator('#demo-email').waitFor();
    if (await page.locator('html').getAttribute('lang') !== locale) {
      await page.locator('.auth-shell__locale-button').click();
    }
    assert.equal(await page.locator('html').getAttribute('lang'), locale);
    await page.locator('#demo-email').fill('manager@demo.ikal.test');
    await page.locator('#demo-password').fill('IkalDemo!2026');
    await page.locator('form button[type=submit]').click();
    await page.waitForURL('**/dashboard', { timeout: 30000 });
    await page.reload();
    await page.waitForURL('**/dashboard');
    const session = await context.request.get(`http://${host}:6102/api/v1/auth/session`);
    assert.equal(session.status(), 200);
    const me = (await session.json()).data;
    assert.equal(me.userType, 'INTERNAL');
    assert.equal(me.devControlsAvailable, false);
    const brand = '00000000-0000-0000-0000-000000000104';
    for (const path of ['/api/v1/dashboard', '/api/v1/hr/employees', '/api/v1/inventory/items',
      '/api/v1/payroll/runs', '/api/v1/accounting/accounts', '/api/v1/purchasing/suppliers',
      `/api/v1/orders?brandId=${brand}`, '/api/v1/content/pages']) {
      const response = await context.request.get(`http://${host}:6102${path}`, { headers: { 'Accept-Language': locale } });
      assert.equal(response.status(), 200, `${locale} management read ${path}: ${await response.text()}`);
    }
    const csrf = (await context.cookies()).find(cookie => cookie.name === 'XSRF-TOKEN')?.value;
    assert.ok(csrf, 'CSRF cookie is required');
    const fileId = createHash('md5').update('dev-file-employee').digest('hex')
      .replace(/(.{8})(.{4})(.{4})(.{4})(.{12})/, '$1-$2-$3-$4-$5');
    const download = await context.request.post(`http://${host}:6102/api/v1/files/${fileId}/download-url`, {
      headers: { 'X-XSRF-TOKEN': decodeURIComponent(csrf), 'Idempotency-Key': crypto.randomUUID() },
    });
    assert.equal(download.status(), 200, await download.text());
    const signed = (await download.json()).data.downloadUrl;
    const content = await context.request.get(signed);
    assert.equal(content.status(), 200);
    assert.match(await content.text(), /IKAL DEMO - SYNTHETIC EMPLOYMENT RECORD/);
    const forbidden = await context.request.post(`http://${host}:6102/api/v1/auth/session/revoke-all`, { data: {} });
    assert.equal(forbidden.status(), 403, 'Cookie writes without CSRF must fail');
    const logout = await context.request.post(`http://${host}:6102/api/v1/auth/session/revoke-all`, {
      headers: { 'X-XSRF-TOKEN': decodeURIComponent(csrf) }, data: {},
    });
    assert.equal(logout.status(), 200);
    assert.equal((await context.request.get(`http://${host}:6102/api/v1/auth/session`)).status(), 401);
    assert.deepEqual(errors, [], `Browser errors in ${locale}`);
    await page.goto(`http://${host}:6101/brands`);
    await page.waitForLoadState('networkidle');
    assert.ok((await page.locator('body').innerText()).length > 100);
    console.log(`${locale}: browser login, reload, domain reads, private attachment, CSRF, logout and public website passed`);
    await context.close();
  }
  const request = await browser.newContext();
  const customerLogin = await request.request.post(`${api}/api/v1/auth/customer/login`, {
    data: { identifier: 'customer@demo.ikal.test', password: 'LuqmaDemo!2026' },
  });
  assert.equal(customerLogin.status(), 200);
  const credential = (await customerLogin.json()).data;
  const refreshed = await request.request.post(`${api}/api/v1/auth/refresh`, {
    data: { refreshToken: credential.refreshToken },
  });
  assert.equal(refreshed.status(), 200, await refreshed.text());
  const rotated = (await refreshed.json()).data;
  assert.equal(rotated.tokenType, 'Local');
  assert.notEqual(rotated.refreshToken, credential.refreshToken);
  const headers = { Authorization: `Local ${rotated.accessToken}` };
  assert.equal((await request.request.get(`${api}/api/v1/security/users`, { headers })).status(), 403);
  assert.equal((await request.request.get(`${api}/api/v1/customer/profile`, {
    headers: { Authorization: 'Bearer invalid' },
  })).status(), 401);
  const menuResponse = await request.request.get(`${api}/api/v1/public/brands/LUQMA/menu?salesChannelCode=IKAL_APP`);
  const menu = (await menuResponse.json()).data;
  console.log('Menu keys:', Object.keys(menu), 'items:', menu.items.length);
  const body = {
    brandId: '00000000-0000-0000-0000-000000000104',
    outletId: '5b690f13-4151-66c3-99ea-efbf8f8e2aa5',
    salesChannelId: menu.salesChannelId,
    orderType: 'PICKUP', paymentMethod: 'CASH', externalOrderId: `demo-check-${crypto.randomUUID()}`,
    items: [{ menuItemId: menu.items[0].id, quantity: 1, modifierIds: [], specificationOptionIds: [] }],
  };
  const quote = await request.request.post(`${api}/api/v1/customer/quotes`, { headers, data: body });
  assert.equal(quote.status(), 200, await quote.text());
  const order = await request.request.post(`${api}/api/v1/customer/orders`, { headers, data: body });
  assert.equal(order.status(), 201, await order.text());
  const placed = (await order.json()).data;
  assert.ok(placed.id ?? placed.orderId, 'Created order has an identifier');
  // This customer endpoint does not implement idempotent command receipts.
  // Do not automatically repeat a purchase after an ambiguous network result.
  console.log('Luqma local auth, authorization isolation, quote and cash order passed:', placed);
} finally {
  await browser.close();
}
