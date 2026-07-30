import { expect, test } from "@playwright/test";

test("disabled Branch Selector deep link fails closed", async ({ page }) => {
  await page.goto("/scope/outlets");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("heading", { name: /Branch selector|اختيار الفرع/u }),
  ).toHaveCount(0);
  await expect(page).toHaveURL(/\/scope\/outlets$/u);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.preference.outlet-id",
  );
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
});
