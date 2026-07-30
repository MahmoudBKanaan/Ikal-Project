import { expect, test } from "@playwright/test";

test("disabled Brand Selector deep link fails closed across refresh", async ({
  page,
}) => {
  await page.goto("/scope/brands");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("heading", { name: /Brand selector|اختيار العلامة/u }),
  ).toHaveCount(0);
  await expect(page).toHaveURL(/\/scope\/brands$/u);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.preference.brand-id",
  );

  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
});
