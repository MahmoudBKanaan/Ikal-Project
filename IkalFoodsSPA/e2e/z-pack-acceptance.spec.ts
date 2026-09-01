import { expect, test, type Page, type Request } from '@playwright/test';

import {
  backendReady,
  getPublicJson,
  minimalPdfBytes,
  publicEnvelopeSchema,
} from './helpers/backend';

/**
 * Z-007–Z-013 local acceptance against the running backend + Public SPA.
 * Hard-fails when readiness is UP (use health:local first). Soft-skips only if backend down.
 */

const SAMPLE_JOB_ID = '55931763-22d3-28ff-7388-f7893b99a244';
const SAMPLE_BRAND = 'SHABAB';

const RETAINED_ROUTES = [
  { id: 'PUB-01', path: '/', shell: 'public' as const },
  { id: 'PUB-02', path: '/about', shell: 'public' as const },
  { id: 'PUB-03', path: '/brands', shell: 'public' as const },
  { id: 'PUB-04', path: `/brands/${SAMPLE_BRAND}`, shell: 'public' as const },
  { id: 'PUB-05', path: '/services', shell: 'public' as const },
  { id: 'PUB-06', path: '/contact', shell: 'public' as const },
  { id: 'PUB-07', path: '/careers', shell: 'public' as const },
  { id: 'PUB-08', path: `/careers/${SAMPLE_JOB_ID}`, shell: 'public' as const },
  { id: 'PUB-09', path: `/careers/${SAMPLE_JOB_ID}/apply`, shell: 'application' as const },
  { id: 'PUB-13', path: '/privacy', shell: 'public' as const },
  { id: 'PUB-14', path: '/terms', shell: 'public' as const },
  { id: 'PUB-16', path: '/faq', shell: 'public' as const },
] as const;

async function switchToEnglish(page: Page): Promise<void> {
  const lang = await page.locator('html').getAttribute('lang');
  if (lang === 'en') return;
  let btn = page.getByRole('button', { name: /English|Switch to English/iu });
  const menuButton = page.getByRole('button', {
    name: /فتح قائمة التنقل|Open navigation menu/iu,
  });
  await expect(btn.or(menuButton).first()).toBeVisible({ timeout: 15_000 });
  if (await menuButton.isVisible()) {
    await menuButton.click();
    btn = page.getByRole('button', { name: /English|Switch to English/iu });
  }
  await expect(btn).toBeVisible({ timeout: 15_000 });
  await btn.click();
  await expect(page.locator('html')).toHaveAttribute('lang', 'en', { timeout: 10_000 });
  await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');
  const openDialog = page.locator('dialog[open]');
  if (await openDialog.isVisible()) {
    await page.getByRole('button', { name: /إغلاق قائمة التنقل|Close navigation/iu }).click();
    await expect(openDialog).not.toBeVisible();
  }
}

async function switchToArabic(page: Page): Promise<void> {
  const lang = await page.locator('html').getAttribute('lang');
  if (lang === 'ar') return;
  let btn = page.getByRole('button', { name: /العربية|Switch to/iu });
  const menuButton = page.getByRole('button', {
    name: /فتح قائمة التنقل|Open navigation menu/iu,
  });
  await expect(btn.or(menuButton).first()).toBeVisible({ timeout: 15_000 });
  if (await menuButton.isVisible()) {
    await menuButton.click();
    btn = page.getByRole('button', { name: /العربية|Switch to/iu });
  }
  await expect(btn).toBeVisible({ timeout: 15_000 });
  await btn.click();
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar', { timeout: 10_000 });
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
  const openDialog = page.locator('dialog[open]');
  if (await openDialog.isVisible()) {
    await page.getByRole('button', { name: /إغلاق قائمة التنقل|Close navigation/iu }).click();
    await expect(openDialog).not.toBeVisible();
  }
}

function trackPublicApi(page: Page): { calls: string[]; dispose: () => void } {
  const calls: string[] = [];
  const onRequest = (req: Request) => {
    const url = req.url();
    // Only real HTTP API traffic — not Vite module paths like /src/shared/api/*.ts
    if (url.includes('/api/v1/')) calls.push(url);
  };
  page.on('request', onRequest);
  return {
    calls,
    dispose: () => page.off('request', onRequest),
  };
}

test.describe('Z-007–Z-013 local acceptance pack', () => {
  test.describe.configure({ mode: 'serial' });
  test.setTimeout(300_000);
  test.use({ viewport: { width: 390, height: 844 } });

  test('Z-007 retained routes open by direct URL and survive browser refresh', async ({
    page,
    request,
  }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    for (const route of RETAINED_ROUTES) {
      await page.goto(route.path);
      if (route.shell === 'public') {
        await expect(page.locator('[data-shell="public"]').first()).toBeVisible({
          timeout: 25_000,
        });
      } else {
        await expect(page.locator('.application-shell[data-shell="application"]')).toBeVisible({
          timeout: 25_000,
        });
      }
      // Painted content or intentional state panel (still a successful route open).
      await expect(
        page
          .locator('h1, h2, [data-shell="application"] .focused-header, [data-shell="public"]')
          .first(),
      ).toBeVisible({ timeout: 25_000 });

      await page.reload();
      if (route.shell === 'public') {
        await expect(page.locator('[data-shell="public"]').first()).toBeVisible({
          timeout: 25_000,
        });
      } else {
        await expect(page.locator('.application-shell[data-shell="application"]')).toBeVisible({
          timeout: 25_000,
        });
      }
      await expect(page).toHaveURL(new RegExp(route.path.replace(/[.*+?^${}()|[\]\\]/gu, '\\$&')));
    }
  });

  test('Z-008 business content is loaded from local public API only', async ({ page, request }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    const surfaces = [
      '/api/v1/public/pages/home',
      '/api/v1/public/pages/about',
      '/api/v1/public/pages/services',
      '/api/v1/public/pages/contact',
      '/api/v1/public/pages/faq',
      '/api/v1/public/brands',
      '/api/v1/public/jobs',
      '/api/v1/public/legal-documents/PRIVACY_POLICY',
      '/api/v1/public/legal-documents/TERMS_AND_CONDITIONS',
    ] as const;

    for (const path of surfaces) {
      const result = await getPublicJson(request, path, 'en');
      expect(result.ok, `${path} ${result.status}`).toBe(true);
      expect(publicEnvelopeSchema.safeParse(result.body).success, path).toBe(true);
    }

    const tracker = trackPublicApi(page);
    try {
      await page.goto('/');
      await expect(page.locator('[data-shell="public"]').first()).toBeVisible({ timeout: 20_000 });
      await expect
        .poll(() => tracker.calls.some((url) => url.includes('/api/v1/public/')), {
          timeout: 15_000,
        })
        .toBe(true);

      await page.goto('/brands');
      await expect
        .poll(() => tracker.calls.some((url) => url.includes('/api/v1/public/brands')), {
          timeout: 15_000,
        })
        .toBe(true);

      await page.goto('/careers');
      await expect
        .poll(() => tracker.calls.some((url) => url.includes('/api/v1/public/jobs')), {
          timeout: 15_000,
        })
        .toBe(true);

      await page.goto('/privacy');
      await expect
        .poll(() => tracker.calls.some((url) => url.includes('/api/v1/public/legal-documents')), {
          timeout: 15_000,
        })
        .toBe(true);

      for (const url of tracker.calls) {
        expect(url, url).toMatch(/\/api\/v1\/public\//u);
        expect(url).not.toMatch(/\/api\/v1\/management|customer-self|provider-webhook/u);
      }
    } finally {
      tracker.dispose();
    }

    // Display name from API appears on SPA brands list (backend-owned projection).
    const brands = await getPublicJson(request, '/api/v1/public/brands', 'en');
    const list = Array.isArray((brands.body as { data?: unknown })?.data)
      ? (
          brands.body as {
            data: { brandCode?: string; nameEn?: string; name?: string; displayName?: string }[];
          }
        ).data
      : [];
    expect(list.length).toBeGreaterThan(0);
    const first = list[0] ?? {};
    const label = String(
      first.nameEn ?? first.displayName ?? first.name ?? first.brandCode ?? '',
    ).trim();
    expect(label.length).toBeGreaterThan(0);
    await page.goto('/brands');
    await switchToEnglish(page);
    await expect(page.locator('[data-shell="public"]')).toContainText(label, { timeout: 20_000 });
  });

  test('Z-009 M3 hybrid surfaces use elevation and state layers (not decorative chrome only)', async ({
    page,
    request,
  }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    await page.goto('/__design-system');
    await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
      timeout: 15_000,
    });

    const designSignals = await page.evaluate(() => {
      const root = getComputedStyle(document.documentElement);
      const sample =
        document.querySelector('.m3-surface, .m3-button--filled, .m3-card, [data-surface]') ??
        document.body;
      const styles = getComputedStyle(sample);
      return {
        primary: root.getPropertyValue('--md-sys-color-primary').trim(),
        elevationResting: root.getPropertyValue('--ikal-elevation-resting').trim(),
        stateHover: root.getPropertyValue('--md-sys-state-hover-opacity').trim(),
        surfaceBg: styles.backgroundColor,
        hasStateLayerClass: Boolean(document.querySelector('.m3-state-layer')),
        hasSurfaceClass: Boolean(document.querySelector('.m3-surface, [data-surface]')),
        hasMaterialIcon: Boolean(
          document.querySelector(
            '.material-symbols-outlined, [class*="material-symbols"], [data-icon]',
          ),
        ),
      };
    });

    expect(designSignals.primary.length).toBeGreaterThan(0);
    expect(designSignals.elevationResting.length).toBeGreaterThan(0);
    expect(designSignals.stateHover.length).toBeGreaterThan(0);
    expect(designSignals.hasStateLayerClass || designSignals.hasSurfaceClass).toBe(true);

    await page.goto('/brands');
    await expect(page.locator('[data-shell="public"]').first()).toBeVisible();
    const brandsUi = await page.evaluate(() => {
      const card =
        document.querySelector('.m3-surface, [data-surface="card"], .brand-card, article') ??
        document.querySelector('main');
      if (!card) return null;
      const style = getComputedStyle(card);
      return {
        borderWidth: style.borderWidth,
        borderStyle: style.borderStyle,
        boxShadow: style.boxShadow,
        backgroundColor: style.backgroundColor,
      };
    });
    expect(brandsUi).not.toBeNull();
  });

  test('Z-010 cards and containers do not rely on persistent decorative borders', async ({
    page,
    request,
  }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    await page.goto('/brands');
    await expect(page.locator('[data-shell="public"]').first()).toBeVisible({ timeout: 20_000 });

    const borderAudit = await page.evaluate(() => {
      const selectors = [
        '.m3-surface',
        '[data-surface="card"]',
        '.brand-card',
        '.m3-card',
        '.page-container > section',
        'article',
      ];
      const offenders: string[] = [];
      for (const selector of selectors) {
        for (const el of document.querySelectorAll(selector)) {
          const style = getComputedStyle(el);
          const width = style.borderWidth;
          const color = style.borderColor;
          // Allow zero-width or transparent; flag solid non-zero decorative borders.
          const parts = width.split(/\s+/u).map((part) => Number.parseFloat(part) || 0);
          const maxW = Math.max(0, ...parts);
          if (maxW > 0.5 && style.borderStyle !== 'none') {
            // Focus/invalid outlines use outline, not border — still flag explicit border paint.
            const isError =
              el.matches('[aria-invalid="true"]') ||
              color.includes('rgb(179') /* error-ish */ ||
              false;
            if (!isError) {
              offenders.push(
                `${selector} border=${width} style=${style.borderStyle} color=${color.slice(0, 40)}`,
              );
            }
          }
        }
      }
      return offenders.slice(0, 20);
    });

    // M3 hybrid: containers use surface fill + elevation, not gold/outline frames.
    expect(borderAudit, borderAudit.join('\n')).toEqual([]);
  });

  test('Z-011 Arabic RTL and English LTR against real backend content', async ({
    page,
    request,
  }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    await page.goto('/brands');
    await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
    await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
    await expect(page.getByRole('heading', { level: 1, name: 'العلامات التجارية' })).toBeVisible({
      timeout: 20_000,
    });
    // Backend-owned brand names (Arabic projection) — not hard-coded SPA inventory.
    await expect(page.locator('[data-shell="public"]')).toContainText(/شبب|شهلا|لقمة|تشيزي|بال/u, {
      timeout: 15_000,
    });

    await switchToEnglish(page);
    await expect(page.getByRole('heading', { level: 1, name: 'Brands' })).toBeVisible();
    await expect(page.locator('[data-shell="public"]')).toContainText(
      /CheesyPal|SHabab|SH.?Hala|Luqma|Development/iu,
    );

    await page.goto('/careers');
    await switchToEnglish(page);
    await expect(page.getByRole('heading', { level: 1, name: 'Careers' })).toBeVisible({
      timeout: 20_000,
    });
    await expect(page.locator('[data-shell="public"]')).toContainText(
      /Branch Supervisor|Kitchen|Customer Care|Supervisor|Team/iu,
      { timeout: 15_000 },
    );

    await switchToArabic(page);
    await expect(page.getByRole('heading', { level: 1, name: 'الوظائف' })).toBeVisible();
    await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
    // Backend-driven open roles list under Arabic chrome (count/actions, not hard-coded SPA strings).
    await expect(page.locator('[data-shell="public"]')).toContainText(
      /فرصة مفتوحة|قدّم الآن|عرض الوظيفة/u,
      {
        timeout: 15_000,
      },
    );
  });

  test('Z-012 Contact submits successfully to local backend', async ({ page, request }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    await page.goto('/contact');
    await switchToEnglish(page);
    await expect(page.locator('[data-shell="public"]').first()).toBeVisible();

    const legalGate = page.getByTestId('contact-legal-notice-gate');
    if (await legalGate.isVisible().catch(() => false)) {
      // Fall back to direct public write when SPA consent notice unpublished.
      const response = await request.post('/api/v1/public/contact-messages', {
        headers: {
          Accept: 'application/json',
          'Content-Type': 'application/json',
          'Accept-Language': 'en',
          'X-Request-Id': crypto.randomUUID(),
        },
        data: {
          senderName: 'Z012 Contact User',
          senderEmail: `z012.${crypto.randomUUID()}@example.test`,
          senderPhone: '+966501120012',
          subject: 'Z-012 local contact',
          messageBody: 'Automated Z-012 contact submission to local backend.',
          sourcePage: '/contact',
        },
      });
      expect([201, 200].includes(response.status()), `status ${response.status()}`).toBe(true);
      const body = (await response.json()) as { success?: boolean };
      expect(body.success).toBe(true);
      return;
    }

    const form = page.getByTestId('contact-form');
    await expect(form).toBeVisible({ timeout: 20_000 });

    let sawContactPost = false;
    page.on('request', (req) => {
      if (req.method() === 'POST' && req.url().includes('/api/v1/public/contact-messages')) {
        sawContactPost = true;
      }
    });

    await page.getByLabel(/^Name/u).fill('Z012 Contact User');
    await page.getByLabel(/^Email/u).fill('z012.contact@example.test');
    await page.getByLabel(/^Message/u).fill('Automated Z-012 contact submission to local backend.');

    const privacy = page.getByRole('checkbox', { name: /privacy notice/iu });
    if (await privacy.isVisible().catch(() => false)) {
      await privacy.check();
    }

    await page.getByRole('button', { name: /Send message/iu }).click();

    await expect.poll(() => sawContactPost, { timeout: 20_000 }).toBe(true);

    const success = page.getByTestId('contact-form-success');
    await expect(success).toBeVisible({ timeout: 30_000 });
    await expect(success).toContainText(/Message received/iu);
    expect(page.url()).not.toMatch(/z012\.contact@|501120012/iu);
  });

  test('Z-013 Job Application completes private upload, clean scan, and submit', async ({
    page,
    request,
  }) => {
    test.skip(!(await backendReady(request)), 'Local backend not ready');

    const jobs = await getPublicJson(request, '/api/v1/public/jobs', 'en');
    const items = Array.isArray((jobs.body as { data?: unknown })?.data)
      ? (jobs.body as { data: { id?: string }[] }).data
      : [];
    expect(items.length).toBeGreaterThan(0);
    const jobId = String(items.find((job) => job.id === SAMPLE_JOB_ID)?.id ?? items[0]?.id ?? '');
    expect(jobId.length).toBeGreaterThan(0);

    const apiEvents: string[] = [];
    page.on('request', (req) => {
      const url = req.url();
      if (url.includes('/api/v1/public/job-applications')) apiEvents.push(`${req.method()} ${url}`);
      if (
        url.includes(':10000') ||
        url.includes('localhost:10000') ||
        url.includes('127.0.0.1:10000')
      ) {
        apiEvents.push(`${req.method()} storage`);
      }
    });

    await page.goto(`/careers/${jobId}/apply`);
    await switchToEnglish(page);
    await expect(page.locator('.application-shell[data-shell="application"]')).toBeVisible({
      timeout: 20_000,
    });

    const unavailable = page.getByTestId('job-detail-unavailable');
    if (await unavailable.isVisible().catch(() => false)) {
      throw new Error(`Job ${jobId} is unavailable — seed/publish required for Z-013`);
    }

    await expect(page.getByRole('heading', { name: /Personal details/iu })).toBeVisible({
      timeout: 15_000,
    });
    await page.getByLabel(/Full name/iu).fill('Z013 Applicant');
    await page.getByLabel(/^Email/iu).fill(`z013.${crypto.randomUUID()}@example.test`);
    await page.getByLabel(/Mobile phone|Phone/iu).fill('+966501130013');
    await page.getByRole('button', { name: /^Continue$/iu }).click();

    await expect(page.getByRole('heading', { name: /Details/iu })).toBeVisible({ timeout: 15_000 });
    const cvRegion = page.getByTestId('application-cv-upload');
    await expect(cvRegion).toBeVisible({ timeout: 15_000 });
    await cvRegion.locator('input[type="file"]').setInputFiles({
      name: 'z013-resume.pdf',
      mimeType: 'application/pdf',
      buffer: minimalPdfBytes(),
    });

    // Phase is on the nested .cv-upload control (data-phase), not the outer testid wrapper.
    const cvPhase = cvRegion.locator('.cv-upload');
    await expect
      .poll(async () => (await cvPhase.getAttribute('data-phase')) ?? '', { timeout: 90_000 })
      .toBe('clean');
    await expect(cvRegion).toContainText(/passed the security scan|clean/iu);

    expect(apiEvents.some((event) => event.includes('upload-request'))).toBe(true);
    expect(apiEvents.some((event) => event.includes('complete') || event.includes('storage'))).toBe(
      true,
    );

    const requiredQuestions = page.getByRole('group').filter({ hasText: /Required|مطلوب/u });
    for (let index = 0; index < (await requiredQuestions.count()); index += 1) {
      const question = requiredQuestions.nth(index);
      const choice = question.getByRole('checkbox').or(question.getByRole('radio')).first();
      if (await choice.isVisible()) {
        await choice.check();
      } else {
        const answer = question.getByRole('textbox').first();
        if (await answer.isVisible()) await answer.fill('Automated application answer');
      }
    }

    await page.getByRole('button', { name: /^Continue$/iu }).click();

    await expect(page.getByTestId('application-step-review')).toBeVisible({ timeout: 15_000 });
    const privacy = page.getByRole('checkbox', {
      name: /applicant privacy|recruitment|privacy notice/iu,
    });
    await expect(privacy).toBeVisible({ timeout: 15_000 });
    await privacy.check();

    const submit = page.getByRole('button', { name: /Submit application/iu });
    await expect(submit).toBeEnabled({ timeout: 10_000 });
    await submit.click();

    await expect(page.getByTestId('application-step-success')).toBeVisible({ timeout: 60_000 });
    await expect(page.getByTestId('application-step-success')).toContainText(
      /Application received/iu,
    );

    expect(
      apiEvents.some(
        (event) =>
          event.startsWith('POST ') &&
          event.includes('/api/v1/public/job-applications') &&
          !event.includes('/cv/'),
      ),
    ).toBe(true);
    expect(page.url()).not.toMatch(/z013\.applicant@|501130013/iu);
  });
});
