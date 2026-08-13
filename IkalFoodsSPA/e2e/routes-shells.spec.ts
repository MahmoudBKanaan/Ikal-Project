import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';

const publicRoutes = [
  '/',
  '/about',
  '/brands',
  '/brands/SHABAB',
  '/services',
  '/contact',
  '/careers',
  '/careers/55931763-22d3-28ff-7388-f7893b99a244',
  '/privacy',
  '/terms',
  '/faq',
] as const;

for (const path of publicRoutes) {
  test(`direct public route ${path} uses the standard browsing shell`, async ({ page }) => {
    await page.goto(path);
    await expect(page.locator('[data-shell="public"]')).toBeVisible();
    await expect(page.locator('.public-header')).toBeVisible();
    const heading = page.getByRole('heading', { level: 1 });
    await expect(heading).toBeVisible();
    await expect(heading).not.toHaveText(/^\s*$/u);
    await expect(page.locator('[data-shell="application"]')).toHaveCount(0);
    await page.reload();
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  });
}

test('job application uses the focused shell without public footer navigation', async ({
  page,
}) => {
  await page.goto('/careers/55931763-22d3-28ff-7388-f7893b99a244/apply');
  await expect(page.locator('.application-shell[data-shell="application"]')).toBeVisible();
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  await expect(page.locator('.public-header')).toHaveCount(0);
  await expect(page.locator('.public-footer')).toHaveCount(0);
  await expect(page.locator('.public-bottom-nav')).toHaveCount(0);
  await expect(page.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '1');
  await page.reload();
  await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
});

test('detail and application back controls use safe direct-entry fallbacks', async ({ page }) => {
  await page.goto('/brands/SHABAB');
  await page.getByRole('link', { name: 'العودة إلى العلامات التجارية' }).click();
  await expect(page).toHaveURL(/\/brands$/u);

  await page.goto('/careers/55931763-22d3-28ff-7388-f7893b99a244');
  await page.getByRole('link', { name: 'العودة إلى الوظائف' }).click();
  await expect(page).toHaveURL(/\/careers$/u);

  await page.goto('/careers/55931763-22d3-28ff-7388-f7893b99a244/apply');
  await page.getByRole('link', { name: 'العودة إلى تفاصيل الوظيفة' }).click();
  await expect(page).toHaveURL(/\/careers\/55931763-22d3-28ff-7388-f7893b99a244$/u);
});

test('new routes start at the top and browser back restores the previous scroll position', async ({
  page,
}) => {
  await page.goto('/');
  const homeHeading = page.getByRole('heading', { level: 1 });
  await expect(homeHeading).toBeVisible({ timeout: 15_000 });
  // RouteFocusManager focuses the initial h1 on the next animation frame. Wait for that
  // initialization before creating the synthetic scroll position, otherwise its focus pass can
  // race this test and restore the document to the top.
  await expect(homeHeading).toBeFocused();
  await page.evaluate(() => {
    document.documentElement.style.minHeight = '3000px';
    document.body.style.height = '3000px';
    window.scrollTo(0, 900);
  });
  await expect.poll(() => page.evaluate(() => window.scrollY)).toBeGreaterThan(800);

  await page
    .getByRole('navigation', { name: 'التنقل الرئيسي' })
    .getByRole('link', { name: 'العلامات التجارية' })
    .click();
  await expect.poll(() => page.evaluate(() => window.scrollY)).toBeLessThan(10);

  await page.goBack();
  await expect(page).toHaveURL(/\/$/u);
  await expect.poll(() => page.evaluate(() => window.scrollY)).toBeGreaterThan(800);
});

test('public bottom navigation exposes five destinations and maps descendant routes', async ({
  page,
}) => {
  const cases = [
    ['/brands/SHABAB', 'brands'],
    ['/careers/55931763-22d3-28ff-7388-f7893b99a244', 'careers'],
    ['/privacy', 'more'],
    ['/terms', 'more'],
    ['/faq', 'more'],
  ] as const;

  for (const [path, destination] of cases) {
    await page.goto(path);
    const navigation = page.getByRole('navigation', { name: 'التنقل الرئيسي' });
    await expect(navigation.locator('.m3-navigation-destination')).toHaveCount(5);
    await expect(navigation.locator(`[data-destination="${destination}"]`)).toHaveAttribute(
      'aria-current',
      'page',
    );
  }
});

test('More opens an accessible sheet, traps Escape, and returns focus', async ({ page }) => {
  await page.goto('/');
  // Let the one-time route-focus frame settle before testing the sheet's own focus restoration.
  await expect(page.getByRole('heading', { level: 1 })).toBeFocused();
  const moreButton = page
    .getByRole('navigation', { name: 'التنقل الرئيسي' })
    .getByRole('button', { name: 'المزيد' });

  await moreButton.click();
  const sheet = page.getByRole('dialog', { name: 'روابط المزيد' });
  await expect(sheet).toBeVisible();
  await expect(sheet.getByRole('link', { name: 'عن إكال' })).toBeVisible();
  await expect(moreButton).toHaveAttribute('aria-expanded', 'true');

  await page.keyboard.press('Escape');
  await expect(sheet).toHaveCount(0);
  await expect(moreButton).toBeFocused();

  await moreButton.click();
  await page
    .getByRole('dialog', { name: 'روابط المزيد' })
    .getByRole('link', { name: 'عن إكال' })
    .click();
  await expect(page.getByRole('heading', { level: 1 })).toBeFocused();
});

test('route navigation focuses the destination heading and clears fixed navigation', async ({
  page,
}) => {
  await page.goto('/');
  await page
    .getByRole('navigation', { name: 'التنقل الرئيسي' })
    .getByRole('link', { name: 'العلامات التجارية' })
    .click();

  await expect(page.getByRole('heading', { level: 1, name: 'العلامات التجارية' })).toBeFocused();

  const clearance = await page.evaluate(() => {
    const shell = document.querySelector<HTMLElement>('.public-shell');
    const navigation = document.querySelector<HTMLElement>('.public-bottom-nav');
    return {
      navigationHeight: navigation?.getBoundingClientRect().height ?? 0,
      paddingBottom: shell ? Number.parseFloat(getComputedStyle(shell).paddingBottom) : 0,
    };
  });
  expect(clearance.paddingBottom).toBeGreaterThanOrEqual(clearance.navigationHeight);
});

test('conditional Cookies and prohibited account URLs use generic unavailable behavior', async ({
  page,
}) => {
  for (const path of ['/cookies', '/login', '/register', '/applicant', '/application-status']) {
    await page.goto(path);
    await expect(page.locator('[data-unavailable="generic"]')).toBeVisible();
    await expect(page.getByRole('heading', { level: 1, name: 'الصفحة غير متاحة' })).toBeVisible();
    await expect(page.locator('form')).toHaveCount(0);
    await expect(page.locator('[data-unavailable="generic"]')).not.toContainText(
      /inactive|unpublished|closed|nonexistent|غير منشور|مغلق/u,
    );
  }
});

test('@a11y standard and focused shells have no automated accessibility violations', async ({
  page,
}) => {
  for (const path of ['/', '/careers/55931763-22d3-28ff-7388-f7893b99a244/apply']) {
    await page.goto(path);
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible({ timeout: 15_000 });
    const results = await new AxeBuilder({ page }).analyze();
    expect(results.violations).toEqual([]);
  }
});
