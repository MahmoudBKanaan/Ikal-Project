import { expect, test, type Page } from '@playwright/test';

import { backendReady } from './helpers/backend';

/**
 * X-015: Complete route suite in Arabic RTL and English LTR.
 * Content-dependent headings require a ready local backend; chrome/list routes prove dir flip offline.
 */

const SAMPLE_JOB_ID = '55931763-22d3-28ff-7388-f7893b99a244';
const SAMPLE_BRAND = 'SHABAB';

type RouteCase = Readonly<{
  path: string;
  /** Exact h1 when the route paints an i18n chrome title independent of CMS body. */
  arHeading?: string | RegExp;
  enHeading?: string | RegExp;
  /** When true, any visible h1 is enough (CMS/API-provided title). */
  anyH1?: boolean;
  /** Focused application shell — assert chrome title text, not necessarily h1. */
  applicationShell?: boolean;
  shell: 'public' | 'application';
}>;

/** Routes whose primary title comes from SPA i18n (stable offline). */
const CHROME_TITLE_ROUTES: readonly RouteCase[] = [
  { path: '/brands', arHeading: 'العلامات التجارية', enHeading: 'Brands', shell: 'public' },
  { path: '/careers', arHeading: 'الوظائف', enHeading: 'Careers', shell: 'public' },
] as const;

/** Full inventory — content routes need published API data for a meaningful h1. */
const PRINCIPAL_ROUTES: readonly RouteCase[] = [
  { path: '/', anyH1: true, shell: 'public' },
  { path: '/about', anyH1: true, shell: 'public' },
  { path: '/brands', arHeading: 'العلامات التجارية', enHeading: 'Brands', shell: 'public' },
  { path: `/brands/${SAMPLE_BRAND}`, anyH1: true, shell: 'public' },
  { path: '/services', anyH1: true, shell: 'public' },
  { path: '/contact', anyH1: true, shell: 'public' },
  { path: '/careers', arHeading: 'الوظائف', enHeading: 'Careers', shell: 'public' },
  { path: `/careers/${SAMPLE_JOB_ID}`, anyH1: true, shell: 'public' },
  {
    path: `/careers/${SAMPLE_JOB_ID}/apply`,
    anyH1: true,
    applicationShell: true,
    shell: 'application',
  },
  { path: '/privacy', anyH1: true, shell: 'public' },
  { path: '/terms', anyH1: true, shell: 'public' },
  { path: '/faq', anyH1: true, shell: 'public' },
] as const;

async function switchToEnglish(page: Page): Promise<void> {
  let switchButton = page.getByRole('button', { name: /English|Switch to English/iu });
  const menuButton = page.getByRole('button', {
    name: /فتح قائمة التنقل|Open navigation menu/iu,
  });
  await expect(switchButton.or(menuButton).first()).toBeVisible({ timeout: 15_000 });
  if (await menuButton.isVisible()) {
    await menuButton.click();
    switchButton = page.getByRole('button', { name: /English|Switch to English/iu });
  }
  await expect(switchButton).toBeVisible({ timeout: 15_000 });
  await switchButton.click();
  await expect(page.locator('html')).toHaveAttribute('lang', 'en', { timeout: 10_000 });
  await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');
  const openDialog = page.locator('dialog[open]');
  if (await openDialog.isVisible()) {
    await page.getByRole('button', { name: /إغلاق قائمة التنقل|Close navigation/iu }).click();
    await expect(openDialog).not.toBeVisible();
  }
}

async function switchToArabic(page: Page): Promise<void> {
  let switchButton = page.getByRole('button', { name: /العربية|Switch to/iu });
  const menuButton = page.getByRole('button', {
    name: /فتح قائمة التنقل|Open navigation menu/iu,
  });
  await expect(switchButton.or(menuButton).first()).toBeVisible({ timeout: 15_000 });
  if (await menuButton.isVisible()) {
    await menuButton.click();
    switchButton = page.getByRole('button', { name: /العربية|Switch to/iu });
  }
  await expect(switchButton).toBeVisible({ timeout: 15_000 });
  await switchButton.click();
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar', { timeout: 10_000 });
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
  const openDialog = page.locator('dialog[open]');
  if (await openDialog.isVisible()) {
    await page.getByRole('button', { name: /إغلاق قائمة التنقل|Close navigation/iu }).click();
    await expect(openDialog).not.toBeVisible();
  }
}

async function assertShell(page: Page, shell: RouteCase['shell']): Promise<void> {
  if (shell === 'public') {
    await expect(page.locator('[data-shell="public"]').first()).toBeVisible();
    await expect(page.locator('.application-shell[data-shell="application"]')).toHaveCount(0);
  } else {
    // Focused chrome + route page both set data-shell="application"; assert the shell frame.
    await expect(page.locator('.application-shell[data-shell="application"]')).toBeVisible();
    await expect(page.locator('.public-bottom-nav')).toHaveCount(0);
  }
}

async function assertRoutePainted(
  page: Page,
  route: RouteCase,
  locale: 'ar' | 'en',
): Promise<void> {
  await assertShell(page, route.shell);

  if (route.applicationShell) {
    // Focused chrome title is a strong, not always the page h1 (h1 is job title when loaded).
    const expectedChrome = locale === 'ar' ? 'طلب التوظيف' : 'Job application';
    await expect(page.locator('.focused-header')).toContainText(expectedChrome);
  }

  if (route.arHeading && locale === 'ar') {
    await expect(page.getByRole('heading', { level: 1, name: route.arHeading })).toBeVisible({
      timeout: 25_000,
    });
    return;
  }
  if (route.enHeading && locale === 'en') {
    await expect(page.getByRole('heading', { level: 1, name: route.enHeading })).toBeVisible({
      timeout: 25_000,
    });
    return;
  }

  if (route.anyH1) {
    if (route.applicationShell) {
      // Apply flow: either job-title h1 or generic unavailable panel (h2) after failed job load.
      const painted = page.locator(
        'h1, .application-shell .state-panel, [data-testid="job-detail-unavailable"]',
      );
      await expect(painted.first()).toBeVisible({ timeout: 25_000 });
      return;
    }
    // Prefer page h1; accept generic unavailable StatePanel (h2) when seed has no parseable body.
    const painted = page.locator(
      'h1, [data-unavailable="generic"] h2, .state-panel[data-variant="unavailable"] h2',
    );
    await expect(painted.first()).toBeVisible({ timeout: 25_000 });
  }
}

test.describe('X-015 chrome bilingual smoke (works without backend)', () => {
  test.use({ viewport: { width: 390, height: 844 } });

  for (const route of CHROME_TITLE_ROUTES) {
    test(`AR RTL chrome ${route.path}`, async ({ page }) => {
      await page.goto(route.path);
      await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
      await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
      await assertRoutePainted(page, route, 'ar');
    });

    test(`EN LTR chrome ${route.path}`, async ({ page }) => {
      await page.goto(route.path);
      await switchToEnglish(page);
      await assertRoutePainted(page, route, 'en');
    });
  }

  test('language switch preserves pathname on brands', async ({ page }) => {
    await page.goto('/brands');
    await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
    await expect(page.getByRole('heading', { level: 1, name: 'العلامات التجارية' })).toBeVisible();

    await switchToEnglish(page);
    await expect(page).toHaveURL(/\/brands/u);
    await expect(page.getByRole('heading', { level: 1, name: 'Brands' })).toBeVisible();

    await switchToArabic(page);
    await expect(page).toHaveURL(/\/brands/u);
    await expect(page.getByRole('heading', { level: 1, name: 'العلامات التجارية' })).toBeVisible();
  });
});

test.describe('X-015 complete route suite Arabic RTL (local backend)', () => {
  test.use({ viewport: { width: 390, height: 844 } });
  test.setTimeout(180_000);

  for (const route of PRINCIPAL_ROUTES) {
    test(`AR RTL ${route.path}`, async ({ page, request }) => {
      test.skip(
        !(await backendReady(request)),
        'Local backend not ready — start backend + infra for full X-015 route suite',
      );

      await page.goto(route.path);
      await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
      await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
      await assertRoutePainted(page, route, 'ar');
    });
  }
});

test.describe('X-015 complete route suite English LTR (local backend)', () => {
  test.use({ viewport: { width: 390, height: 844 } });
  test.setTimeout(180_000);

  for (const route of PRINCIPAL_ROUTES) {
    test(`EN LTR ${route.path}`, async ({ page, request }) => {
      test.skip(
        !(await backendReady(request)),
        'Local backend not ready — start backend + infra for full X-015 route suite',
      );

      await page.goto(route.path);
      await switchToEnglish(page);
      await assertRoutePainted(page, route, 'en');
    });
  }
});
