import { expect, test } from "@playwright/test";

test("disabled Menu List deep link fails closed", async ({ page }) => {
  await page.goto("/menus");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("heading", { name: /Menus|القوائم/u }),
  ).toHaveCount(0);
  await expect(page).toHaveURL(/\/menus$/u);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.menu",
  );
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
});

test("disabled Menu detail deep link fails closed", async ({ page }) => {
  await page.goto("/menus/00000000-0000-4000-8000-000000000001");
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(
    page.getByRole("heading", { name: /Menu detail|تفاصيل القائمة/u }),
  ).toHaveCount(0);
});
