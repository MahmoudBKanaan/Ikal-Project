import { expect, test } from "@playwright/test";

test("disabled dashboard direct navigation fails closed across refresh", async ({
  page,
}) => {
  await page.goto("/dashboard");

  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(page.getByText("IFM-DASHBOARD-PROJECTION")).toHaveCount(0);
  await expect(
    page.getByRole("link", { name: /Dashboard|لوحة التحكم/u }),
  ).toHaveCount(0);

  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
});
