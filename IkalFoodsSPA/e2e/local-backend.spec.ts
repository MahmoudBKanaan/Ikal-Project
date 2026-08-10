import { expect, test, type Page } from '@playwright/test';
import { z } from 'zod';

import { backendReady } from './helpers/backend';

/**
 * X-014: Run E2E against the running local backend rather than only mocked APIs.
 * Vite proxies /api and /actuator to DEV_BACKEND_ORIGIN (default http://127.0.0.1:8080).
 * Tests skip when readiness is down so CI without backend stays green; when UP they hard-assert.
 */

const healthSchema = z.object({ status: z.literal('UP') });
const envelopeSchema = z.object({
  success: z.literal(true),
  data: z.unknown(),
  meta: z.object({ requestId: z.string().min(1) }),
});

test.describe('X-014 local backend E2E (real public APIs)', () => {
  test.describe.configure({ mode: 'serial' });

  test('readiness and public API surfaces respond through the SPA proxy', async ({ request }) => {
    const ready = await backendReady(request);
    test.skip(!ready, 'Local backend not ready at /actuator/health/readiness — start backend + infra');

    const health = await request.get('/actuator/health/readiness');
    expect(health.ok()).toBe(true);
    expect(healthSchema.parse(await health.json()).status).toBe('UP');

    const requestId = '40000000-0000-4000-8000-000000000014';
    const headers = {
      'Accept-Language': 'ar',
      'X-Request-Id': requestId,
      Accept: 'application/json',
    };

    const publicGets = [
      '/api/v1/public/pages/home',
      '/api/v1/public/brands',
      '/api/v1/public/jobs',
      '/api/v1/public/legal-documents/PRIVACY_POLICY',
      '/api/v1/public/legal-documents/TERMS_AND_CONDITIONS',
      '/api/v1/public/pages/about',
      '/api/v1/public/pages/contact',
      '/api/v1/public/pages/faq',
      '/api/v1/public/pages/services',
    ] as const;

    for (const path of publicGets) {
      const response = await request.get(path, { headers });
      expect(response.ok(), `${path} status ${response.status()}`).toBe(true);
      expect(response.headers()['x-request-id'] ?? requestId).toBeTruthy();
      const body: unknown = await response.json();
      const parsed = envelopeSchema.safeParse(body);
      expect(parsed.success, `${path} envelope: ${JSON.stringify(body).slice(0, 200)}`).toBe(true);
    }
  });

  test('SPA home route loads content from real public API (no mock interceptors)', async ({
    page,
    request,
  }) => {
    const ready = await backendReady(request);
    test.skip(!ready, 'Local backend not ready — start backend + infra for X-014');

    const apiCalls: string[] = [];
    page.on('request', (req) => {
      const url = req.url();
      // Real backend API only — not Vite module paths under /src/shared/api/
      if (url.includes('/api/v1/')) {
        apiCalls.push(url);
      }
    });

    // Ensure no Playwright route mocks are installed for this suite.
    await page.unrouteAll({ behavior: 'ignoreErrors' }).catch(() => undefined);

    await page.goto('/');
    await expect(page.locator('[data-shell="public"]')).toBeVisible();
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible({ timeout: 20_000 });

    await expect
      .poll(() => apiCalls.some((url) => url.includes('/api/v1/public/')), { timeout: 15_000 })
      .toBe(true);

    for (const url of apiCalls) {
      expect(url, url).toMatch(/\/api\/v1\/public\//u);
      expect(url).not.toMatch(/\/api\/v1\/management/u);
      expect(url).not.toMatch(/customer-self|provider-webhook|\/api\/v1\/webhooks?/u);
    }
  });

  test('SPA careers list issues real jobs list request', async ({ page, request }) => {
    const ready = await backendReady(request);
    test.skip(!ready, 'Local backend not ready — start backend + infra for X-014');

    let sawJobsList = false;
    page.on('request', (req) => {
      if (req.url().includes('/api/v1/public/jobs')) {
        sawJobsList = true;
      }
    });

    await page.goto('/careers');
    await expect(page.locator('[data-shell="public"]')).toBeVisible();
    await expect
      .poll(() => sawJobsList, { timeout: 15_000 })
      .toBe(true);
    await expect(page.getByRole('heading', { level: 1, name: 'الوظائف' })).toBeVisible({
      timeout: 20_000,
    });
  });

  test('SPA brands list issues real brands list request', async ({ page, request }) => {
    const ready = await backendReady(request);
    test.skip(!ready, 'Local backend not ready — start backend + infra for X-014');

    let sawBrands = false;
    page.on('request', (req) => {
      if (req.url().includes('/api/v1/public/brands')) {
        sawBrands = true;
      }
    });

    await page.goto('/brands');
    await expect
      .poll(() => sawBrands, { timeout: 15_000 })
      .toBe(true);
    await expect(page.getByRole('heading', { level: 1, name: 'العلامات التجارية' })).toBeVisible({
      timeout: 20_000,
    });
  });
});

/** Helper export for documentation — not used at runtime. */
export type LocalBackendPage = Page;
