import { expect, test } from '@playwright/test';

test('visible language switch preserves pathname, query and hash', async ({ page }) => {
  await page.goto('/?source=local#main-content');
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
  const urlBeforeSwitch = page.url();
  const heading = page.getByRole('heading', { level: 1 });
  const arabicHeading = await heading.textContent();
  expect(arabicHeading?.trim()).toBeTruthy();

  await page.getByRole('button', { name: /English/u }).click();

  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');
  expect(page.url()).toBe(urlBeforeSwitch);
  await expect(heading).not.toHaveText(/^\s*$/u);
  await expect(heading).not.toHaveText(arabicHeading ?? '');
});
