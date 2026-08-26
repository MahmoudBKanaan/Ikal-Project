import { expect, test } from '@playwright/test';

import type { Page } from '@playwright/test';

async function switchLanguage(page: Page, languageName: RegExp): Promise<void> {
  const visibleSwitch = page.getByRole('button', { name: languageName });
  if (await visibleSwitch.isVisible()) {
    await visibleSwitch.click();
    return;
  }

  await page.getByRole('button', { name: /فتح قائمة التنقل|Open navigation menu/u }).click();
  await page.getByRole('dialog').getByRole('button', { name: languageName }).click();
}

test('visible language switch preserves pathname, query and hash', async ({ page }) => {
  await page.goto('/?source=local#main-content');
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
  const urlBeforeSwitch = page.url();
  const heading = page.getByRole('heading', { level: 1 });
  const arabicHeading = await heading.textContent();
  expect(arabicHeading?.trim()).toBeTruthy();

  await switchLanguage(page, /English/u);

  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');
  expect(page.url()).toBe(urlBeforeSwitch);
  const englishHeading = page.getByRole('heading', { level: 1 });
  await expect(englishHeading).toBeVisible({ timeout: 25_000 });
  await expect(englishHeading).not.toHaveText(/^\s*$/u);
  await expect(englishHeading).not.toHaveText(arabicHeading ?? '');
});

test('selected language and document direction survive a page refresh', async ({ page }) => {
  await page.goto('/services');
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');

  await switchLanguage(page, /English/u);
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');

  await page.reload();
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(page.locator('html')).toHaveAttribute('dir', 'ltr');

  await switchLanguage(page, /العربية/u);
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
  await page.reload();
  await expect(page.locator('html')).toHaveAttribute('lang', 'ar');
  await expect(page.locator('html')).toHaveAttribute('dir', 'rtl');
});
