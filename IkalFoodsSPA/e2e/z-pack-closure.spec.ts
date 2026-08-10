import { expect, test } from '@playwright/test';

import { backendReady, getPublicJson } from './helpers/backend';

/**
 * Z-014 partial (public side) + Z-015 generic unavailable behavior.
 * Management-side list APIs are authenticated; DB observability is recorded in evidence.
 */

const FAKE_UUID = '00000000-0000-4000-8000-00000000dead';
const FAKE_BRAND = 'NOTAREALBRAND999';

test.describe('Z-014 / Z-015 closure acceptance', () => {
  test.setTimeout(120_000);
  test.use({ viewport: { width: 390, height: 844 } });

  test('Z-015 missing job and brand use generic unavailable (no cause leak)', async ({
    page,
    request,
  }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    // API: missing job is non-success / not a published body with cause strings.
    const job = await getPublicJson(request, `/api/v1/public/jobs/${FAKE_UUID}`, 'en');
    expect(job.ok).toBe(false);
    const jobBody = JSON.stringify(job.body ?? {});
    expect(jobBody).not.toMatch(/inactive|unpublished|closed|draft|deleted/i);

    const brand = await getPublicJson(request, `/api/v1/public/brands/${FAKE_BRAND}`, 'en');
    expect(brand.ok).toBe(false);
    const brandBody = JSON.stringify(brand.body ?? {});
    expect(brandBody).not.toMatch(/inactive|unpublished|closed|draft|deleted/i);

    // SPA job detail: generic unavailable surface.
    await page.goto(`/careers/${FAKE_UUID}`);
    await expect(
      page.locator('[data-unavailable="generic"], [data-testid="job-detail-unavailable"]').first(),
    ).toBeVisible({ timeout: 20_000 });
    await expect(page.locator('body')).not.toContainText(
      /inactive|unpublished|closed|nonexistent|draft cause/iu,
    );

    // SPA brand detail: generic unavailable / error without cause strings.
    await page.goto(`/brands/${FAKE_BRAND}`);
    await expect(page.locator('[data-shell="public"]').first()).toBeVisible({ timeout: 20_000 });
    await expect(page.locator('body')).not.toContainText(
      /inactive|unpublished|closed|nonexistent brand id/iu,
    );
  });

  test('Z-015 prohibited account routes stay generic unavailable', async ({ page, request }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    for (const path of ['/login', '/register', '/applicant', '/application-status', '/cookies']) {
      await page.goto(path);
      await expect(page.locator('[data-unavailable="generic"]')).toBeVisible({ timeout: 15_000 });
      await expect(page.locator('form')).toHaveCount(0);
      await expect(page.locator('[data-unavailable="generic"]')).not.toContainText(
        /inactive|unpublished|closed|nonexistent/iu,
      );
    }
  });

  test('Z-014 public receipts remain management-compatible (id + status only)', async ({
    request,
  }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    // Fresh contact write when rate budget allows; otherwise skip write and still assert authz.
    const contact = await request.post('/api/v1/public/contact-messages', {
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
        'Accept-Language': 'en',
        'X-Request-Id': crypto.randomUUID(),
      },
      data: {
        senderName: 'Z014 Observer',
        senderEmail: 'z014.observe@example.test',
        messageBody:
          'Z-014 observability probe message for local management queue. Synthetic only.',
        sourcePage: '/contact',
        privacyAcknowledged: true,
      },
    });

    if ([200, 201].includes(contact.status())) {
      const contactJson = (await contact.json()) as {
        success?: boolean;
        data?: Record<string, unknown>;
      };
      expect(contactJson.success).toBe(true);
      expect(contactJson.data?.id).toBeTruthy();
      expect(contactJson.data?.status).toBeTruthy();
      const serialized = JSON.stringify(contactJson.data);
      expect(serialized).not.toMatch(/z014\.observe@|Z014 Observer/iu);
    } else {
      // 429 rate-limit is an acceptable local anti-abuse outcome after prior Z drills.
      expect([400, 422, 429].includes(contact.status()), `contact ${contact.status()}`).toBe(true);
      test.info().annotations.push({
        type: 'note',
        description: `Contact write returned ${contact.status()} — observability relies on prior NEW rows + management authz checks`,
      });
    }

    // Unauthenticated management list must not leak (requires recruitment.application.read).
    const apps = await request.get('/api/v1/recruitment/applications');
    expect([401, 403].includes(apps.status()), `apps ${apps.status()}`).toBe(true);

    const contactsMgmt = await request.get('/api/v1/content/contact-messages');
    expect([401, 403].includes(contactsMgmt.status()), `contacts ${contactsMgmt.status()}`).toBe(
      true,
    );
  });
});

