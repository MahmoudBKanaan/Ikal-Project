import AxeBuilder from '@axe-core/playwright';
import { expect, test } from '@playwright/test';

test('@a11y local design-system reference renders its complete live inventory', async ({
  page,
}) => {
  await page.goto('/__design-system');
  await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible();
  await expect(page.getByRole('heading', { name: /Live token inventory \(\d+\)/ })).toBeVisible();
  expect(await page.locator('.design-reference__token').count()).toBeGreaterThan(100);
  await expect(page.getByText('Material Symbols Rounded — approved registry')).toBeVisible();

  const results = await new AxeBuilder({ page }).analyze();
  expect(results.violations).toEqual([]);
});

test('directional structures mirror while business icons remain unchanged', async ({ page }) => {
  await page.goto('/__design-system');
  const navigation = page.getByRole('navigation', { name: 'Navigation example' });
  const home = navigation.getByText('Home');
  const more = navigation.getByText('More');
  // Gallery also embeds an application stepper progressbar — scope to the direction demo.
  const progress = page.getByRole('progressbar', { name: '65 percent' });
  const indicator = progress.locator('.m3-linear-progress__indicator');

  const [rtlHome, rtlMore, rtlProgress, rtlIndicator] = await Promise.all([
    home.boundingBox(),
    more.boundingBox(),
    progress.boundingBox(),
    indicator.boundingBox(),
  ]);
  expect(rtlHome?.x).toBeGreaterThan(rtlMore?.x ?? Number.POSITIVE_INFINITY);
  expect(Math.round((rtlIndicator?.x ?? 0) + (rtlIndicator?.width ?? 0))).toBe(
    Math.round((rtlProgress?.x ?? 0) + (rtlProgress?.width ?? 0)),
  );

  const directionalTransform = await page
    .locator('.design-reference__direction-demo [data-directional-icon="true"]')
    .first()
    .evaluate((element) => getComputedStyle(element).transform);
  const businessTransform = await page
    .locator('.design-reference__direction-demo .material-symbols-rounded')
    .filter({ hasText: 'business' })
    .evaluate((element) => getComputedStyle(element).transform);
  expect(directionalTransform).not.toBe('none');
  expect(businessTransform).toBe('none');

  await page.evaluate(() => {
    document.documentElement.dir = 'ltr';
  });
  const [ltrHome, ltrMore, ltrProgress, ltrIndicator] = await Promise.all([
    home.boundingBox(),
    more.boundingBox(),
    progress.boundingBox(),
    indicator.boundingBox(),
  ]);
  expect(ltrHome?.x).toBeLessThan(ltrMore?.x ?? Number.NEGATIVE_INFINITY);
  expect(Math.round(ltrIndicator?.x ?? 0)).toBe(Math.round(ltrProgress?.x ?? 0));
});

test('long bilingual, diacritic and mixed-direction fixtures do not clip at 390x844', async ({
  page,
}) => {
  await page.goto('/__design-system');
  const stressItems = page.locator('.localization-stress > *');
  await expect(stressItems).toHaveCount(5);
  const clipping = await stressItems.evaluateAll((elements) =>
    elements.map((element) => ({
      clientWidth: element.clientWidth,
      scrollWidth: element.scrollWidth,
      text: element.textContent,
    })),
  );
  for (const item of clipping) expect(item.scrollWidth).toBeLessThanOrEqual(item.clientWidth);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
  await expect(page.getByText(/نُرَحِّبُ/u)).toBeVisible();
  await expect(page.locator('.localization-stress [data-bidi-kind="mixed"]')).toContainText(
    'careers@example.test',
  );
});
