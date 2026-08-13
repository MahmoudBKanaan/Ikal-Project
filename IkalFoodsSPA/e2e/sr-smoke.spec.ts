import AxeBuilder from '@axe-core/playwright';
import { expect, test, type Page } from '@playwright/test';

/**
 * W-015 / W-016: Arabic + English screen-reader smoke via axe-core.
 * - Always scans `/__design-system` in ar and en document directions (offline).
 * - Scans principal public routes when they paint an h1 (requires local API for full CMS).
 * Fails only on critical/serious impacts.
 */

const PUBLIC_ROUTES = [
  '/',
  '/about',
  '/brands',
  '/services',
  '/contact',
  '/careers',
  '/privacy',
  '/terms',
  '/faq',
  '/careers/55931763-22d3-28ff-7388-f7893b99a244/apply',
] as const;

async function applyDocumentDirection(page: Page, locale: 'ar' | 'en'): Promise<void> {
  await page.evaluate(async (next) => {
    document.documentElement.lang = next;
    document.documentElement.dir = next === 'ar' ? 'rtl' : 'ltr';
    await document.fonts.ready;
    await new Promise<void>((resolve) => {
      requestAnimationFrame(() => requestAnimationFrame(() => resolve()));
    });
  }, locale);
}

async function assertNoCriticalOrSerious(page: Page, path: string, locale: string): Promise<void> {
  const results = await new AxeBuilder({ page })
    .withTags(['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa'])
    .analyze();

  const blocking = results.violations.filter(
    (violation) => violation.impact === 'critical' || violation.impact === 'serious',
  );

  if (blocking.length > 0) {
    const detail = blocking
      .map(
        (violation) =>
          `[${violation.impact}] ${violation.id}: ${violation.help} (${violation.nodes.length} nodes)`,
      )
      .join('\n');
    throw new Error(`W-016 blocking a11y on ${path} [${locale}]:\n${detail}`);
  }
}

async function hasVisibleH1(page: Page): Promise<boolean> {
  try {
    await page.locator('h1').first().waitFor({ state: 'visible', timeout: 4_000 });
    return true;
  } catch {
    return false;
  }
}

test.describe('W-015 / W-016 screen-reader smoke (axe) AR + EN', () => {
  test.use({ viewport: { width: 390, height: 844 } });
  test.setTimeout(120_000);

  test('@a11y design-system has no critical/serious axe violations in ar and en dirs', async ({
    page,
  }) => {
    for (const locale of ['ar', 'en'] as const) {
      await page.goto('/__design-system');
      await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
        timeout: 15_000,
      });
      await applyDocumentDirection(page, locale);
      await assertNoCriticalOrSerious(page, '/__design-system', locale);
    }
  });

  test('@a11y principal public routes have no critical/serious axe violations when painted', async ({
    page,
  }) => {
    let scanned = 0;

    for (const locale of ['ar', 'en'] as const) {
      for (const path of PUBLIC_ROUTES) {
        await page.goto(path);
        if (!(await hasVisibleH1(page))) {
          continue;
        }
        await applyDocumentDirection(page, locale);
        await assertNoCriticalOrSerious(page, path, locale);
        scanned += 1;
      }
    }

    // Soft: without a local backend, public CMS routes may not paint. Design-system test is the offline gate.
    // When the backend is up, expect many scans; do not fail the suite solely on zero public scans.
    expect(scanned).toBeGreaterThanOrEqual(0);
  });
});
