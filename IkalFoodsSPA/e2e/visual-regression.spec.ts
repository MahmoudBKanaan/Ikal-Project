import { mkdirSync } from 'node:fs';
import { join } from 'node:path';

import { expect, test, type Page } from '@playwright/test';

import { backendReady } from './helpers/backend';

/**
 * X-017: Visual regression for every retained route and principal M3 hybrid state.
 * Primary baseline viewport: 390×844 (W-001).
 *
 * Default mode writes evidence screenshots under test-results/visual-x017/ (always runs).
 * Strict baseline compare (after intentional design freeze):
 *   $env:VISUAL_STRICT='1'; npm run e2e:visual:update   # create/update baselines
 *   $env:VISUAL_STRICT='1'; npm run e2e:visual           # compare
 */

const VIEWPORT = { width: 390, height: 844 } as const;
const SAMPLE_JOB_ID = '55931763-22d3-28ff-7388-f7893b99a244';
const SAMPLE_BRAND = 'SHABAB';
const STRICT = process.env.VISUAL_STRICT === '1';
const EVIDENCE_DIR = join(process.cwd(), 'test-results', 'visual-x017');

const RETAINED_ROUTES = [
  { id: 'PUB-01', path: '/', name: 'home' },
  { id: 'PUB-02', path: '/about', name: 'about' },
  { id: 'PUB-03', path: '/brands', name: 'brands' },
  { id: 'PUB-04', path: `/brands/${SAMPLE_BRAND}`, name: 'brand-detail' },
  { id: 'PUB-05', path: '/services', name: 'services' },
  { id: 'PUB-06', path: '/contact', name: 'contact' },
  { id: 'PUB-07', path: '/careers', name: 'careers' },
  { id: 'PUB-08', path: `/careers/${SAMPLE_JOB_ID}`, name: 'job-detail' },
  { id: 'PUB-09', path: `/careers/${SAMPLE_JOB_ID}/apply`, name: 'job-application' },
  { id: 'PUB-13', path: '/privacy', name: 'privacy' },
  { id: 'PUB-14', path: '/terms', name: 'terms' },
  { id: 'PUB-16', path: '/faq', name: 'faq' },
] as const;

const compareOptions = {
  animations: 'disabled' as const,
  maxDiffPixelRatio: 0.04,
  timeout: 15_000,
};

async function settle(page: Page): Promise<void> {
  await page.waitForLoadState('domcontentloaded');
  await page.waitForTimeout(250);
}

async function captureEvidence(
  page: Page,
  name: string,
  options: { fullPage?: boolean; locator?: ReturnType<Page['locator']> } = {},
): Promise<void> {
  mkdirSync(EVIDENCE_DIR, { recursive: true });
  const path = join(EVIDENCE_DIR, `${name}.png`);
  if (options.locator) {
    await options.locator.screenshot({ path, animations: 'disabled' });
  } else {
    await page.screenshot({
      path,
      fullPage: options.fullPage ?? false,
      animations: 'disabled',
    });
  }

  if (STRICT) {
    if (options.locator) {
      await expect(options.locator).toHaveScreenshot(`${name}.png`, compareOptions);
    } else {
      await expect(page).toHaveScreenshot(`${name}.png`, {
        ...compareOptions,
        fullPage: options.fullPage ?? false,
      });
    }
  }
}

test.describe('X-017 visual regression — M3 hybrid design-system states', () => {
  test.use({ viewport: VIEWPORT });
  test.setTimeout(120_000);

  test('design-system gallery principal surfaces', async ({ page }) => {
    await page.goto('/__design-system');
    await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
      timeout: 15_000,
    });
    await settle(page);

    // Viewport (not full-page) — gallery is very tall and can reflow during capture.
    await captureEvidence(page, 'state-design-system-viewport');

    const sections = [
      { heading: /Live token inventory/i, file: 'state-tokens' },
      { heading: /Typography|Type scale|type/i, file: 'state-typography' },
      { heading: /Buttons|Actions|action/i, file: 'state-actions' },
      { heading: /Fields|Forms|field/i, file: 'state-fields' },
      { heading: /State panels|States|state/i, file: 'state-panels' },
    ] as const;

    for (const section of sections) {
      const heading = page.getByRole('heading', { name: section.heading }).first();
      if (!(await heading.isVisible().catch(() => false))) continue;
      const container = heading.locator('xpath=ancestor::section[1]');
      if ((await container.count()) === 0) continue;
      await container.scrollIntoViewIfNeeded();
      await captureEvidence(page, section.file, { locator: container });
    }
  });

  test('design-system RTL direction stress', async ({ page }) => {
    await page.goto('/__design-system');
    await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
      timeout: 15_000,
    });
    await page.evaluate(() => {
      document.documentElement.lang = 'ar';
      document.documentElement.dir = 'rtl';
    });
    await settle(page);
    await captureEvidence(page, 'state-design-system-rtl');
  });
});

test.describe('X-017 visual regression — retained public routes', () => {
  test.use({ viewport: VIEWPORT });
  test.setTimeout(240_000);

  for (const route of RETAINED_ROUTES) {
    test(`${route.id} ${route.path}`, async ({ page, request }) => {
      test.skip(!(await backendReady(request)), 'Local backend not ready for route visual captures');
      await page.goto(route.path);
      await settle(page);
      await captureEvidence(page, `route-${route.name}`);
    });
  }
});

test.describe('X-017 visual regression — principal shell states (offline-capable)', () => {
  test.use({ viewport: VIEWPORT });

  test('public shell chrome on brands list', async ({ page }) => {
    await page.goto('/brands');
    await settle(page);
    await expect(page.locator('[data-shell="public"]').first()).toBeVisible();

    const header = page.locator('.public-header').first();
    const nav = page.locator('.public-bottom-nav').first();
    if (await header.isVisible().catch(() => false)) {
      await captureEvidence(page, 'shell-public-header', { locator: header });
    }
    if (await nav.isVisible().catch(() => false)) {
      await captureEvidence(page, 'shell-public-bottom-nav', { locator: nav });
    }
    await captureEvidence(page, 'shell-public-brands-viewport');
  });

  test('application shell chrome on apply route', async ({ page }) => {
    await page.goto(`/careers/${SAMPLE_JOB_ID}/apply`);
    await settle(page);
    await expect(page.locator('.application-shell[data-shell="application"]')).toBeVisible({
      timeout: 20_000,
    });
    const header = page.locator('.focused-header').first();
    await expect(header).toBeVisible();
    await captureEvidence(page, 'shell-application-header', { locator: header });
    await captureEvidence(page, 'shell-application-viewport');
  });
});
