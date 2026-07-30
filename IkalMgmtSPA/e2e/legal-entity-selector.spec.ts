import { expect, test } from "@playwright/test";

test("disabled Legal Entity Selector deep link fails closed", async ({
  page,
}) => {
  await page.goto("/scope/legal-entities");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("heading", {
      name: /Legal entity selector|اختيار الكيان القانوني/u,
    }),
  ).toHaveCount(0);
  await expect(page).toHaveURL(/\/scope\/legal-entities$/u);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.preference.legal-entity-id",
  );
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
});
