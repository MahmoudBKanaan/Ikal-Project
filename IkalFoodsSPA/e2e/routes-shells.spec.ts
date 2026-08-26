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
  await page.setViewportSize({ width: 1440, height: 900 });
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

test('public header exposes every destination directly and maps descendant routes', async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 900 });
  const cases = [
    ['/brands/SHABAB', 'brands'],
    ['/careers/55931763-22d3-28ff-7388-f7893b99a244', 'careers'],
    ['/privacy', 'faq'],
    ['/terms', 'faq'],
    ['/faq', 'faq'],
  ] as const;

  for (const [path, destination] of cases) {
    await page.goto(path);
    const navigation = page.getByRole('navigation', { name: 'التنقل الرئيسي' });
    await expect(navigation.locator('.m3-navigation-destination')).toHaveCount(7);
    await expect(navigation.locator(`[data-destination="${destination}"]`)).toHaveAttribute(
      'aria-current',
      'page',
    );
  }
});

test('one public bar contains the new logo, every category, and language switcher', async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.goto('/');

  const header = page.locator('.public-header');
  const navigation = page.getByRole('navigation', { name: 'التنقل الرئيسي' });
  await expect(header).toHaveCount(1);
  await expect(header.locator('.public-bottom-nav')).toHaveCount(1);
  await expect(header.locator('.language-switch')).toBeVisible();
  await expect(header.locator('.public-header__brand img')).toHaveAttribute(
    'src',
    /IkalLogo-01[^/]*\.webp/u,
  );
  for (const label of [
    'الرئيسية',
    'العلامات التجارية',
    'الخدمات',
    'الوظائف',
    'تواصل معنا',
    'عن إكال',
    'الأسئلة الشائعة',
  ]) {
    await expect(navigation.getByRole('link', { name: label, exact: true })).toBeVisible();
  }
  await expect(navigation.getByRole('link', { name: 'سياسة الخصوصية', exact: true })).toHaveCount(0);
  await expect(navigation.getByRole('link', { name: 'الشروط والأحكام', exact: true })).toHaveCount(0);

  await expect(navigation.getByRole('button', { name: 'المزيد' })).toHaveCount(0);
  await expect(page.getByRole('dialog', { name: 'روابط المزيد' })).toHaveCount(0);
});

for (const viewport of [
  { name: 'mobile', width: 390, height: 844 },
  { name: 'tablet', width: 1024, height: 768 },
] as const) {
  test(`${viewport.name} header uses a full-screen vertical navigation menu`, async ({ page }) => {
    await page.setViewportSize(viewport);
    await page.goto('/brands');

    const header = page.locator('.public-header');
    await expect(header.locator('.public-header__brand')).toBeVisible();
    await expect(header.getByRole('button', { name: 'فتح قائمة التنقل' })).toBeVisible();
    await expect(header.locator('.public-bottom-nav')).not.toBeVisible();
    await expect(header.locator('.language-switch')).not.toBeVisible();

    await header.getByRole('button', { name: 'فتح قائمة التنقل' }).click();
    const dialog = page.getByRole('dialog', { name: 'قائمة التنقل' });
    await expect(dialog).toBeVisible();
    await expect(dialog.locator('.language-switch')).toBeVisible();

    const metrics = await dialog.evaluate((element) => {
      const links = [...element.querySelectorAll<HTMLElement>('.m3-navigation-destination')];
      const rect = element.getBoundingClientRect();
      return {
        width: rect.width,
        height: rect.height,
        viewportWidth: document.documentElement.clientWidth,
        viewportHeight: window.innerHeight,
        linkLefts: links.map((link) => Math.round(link.getBoundingClientRect().left)),
        linkTops: links.map((link) => Math.round(link.getBoundingClientRect().top)),
      };
    });

    expect(metrics.width).toBeGreaterThanOrEqual(metrics.viewportWidth - 1);
    expect(metrics.height).toBeGreaterThanOrEqual(metrics.viewportHeight - 1);
    expect(new Set(metrics.linkLefts).size).toBe(1);
    expect(metrics.linkTops).toEqual([...metrics.linkTops].sort((a, b) => a - b));

    await dialog.getByRole('link', { name: 'الرئيسية', exact: true }).click();
    await expect(dialog).not.toBeVisible();
    await expect(page).toHaveURL(/\/$/u);
  });
}

test('route navigation focuses the destination heading below sticky top navigation', async ({
  page,
}) => {
  await page.setViewportSize({ width: 1440, height: 900 });
  await page.goto('/');
  await page
    .getByRole('navigation', { name: 'التنقل الرئيسي' })
    .getByRole('link', { name: 'العلامات التجارية' })
    .click();

  await expect(page.getByRole('heading', { level: 1, name: 'العلامات التجارية' })).toBeFocused();

  const clearance = await page.evaluate(() => {
    const header = document.querySelector<HTMLElement>('.public-header');
    const navigation = document.querySelector<HTMLElement>('.public-bottom-nav');
    return {
      headerPosition: header ? getComputedStyle(header).position : '',
      navigationInsideHeader: Boolean(header && navigation && header.contains(navigation)),
    };
  });
  expect(clearance.headerPosition).toBe('sticky');
  expect(clearance.navigationInsideHeader).toBe(true);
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
