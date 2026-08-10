import { expect, test } from "@playwright/test";

test("disabled Delivery Board direct URL and refresh fail closed", async ({
  page,
}) => {
  const apiRequests: string[] = [];
  page.on("request", (request) => {
    if (
      ["fetch", "xhr"].includes(request.resourceType()) &&
      request.url().includes("/api/")
    ) {
      apiRequests.push(request.url());
    }
  });
  await page.goto("/delivery");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("heading", { name: /Delivery Board|لوحة التوصيل/u }),
  ).toHaveCount(0);
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(page).toHaveURL(/\/delivery$/u);
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.delivery",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});

test("Delivery has no dead application navigation entry", async ({ page }) => {
  await page.goto("/");
  await expect(
    page.getByRole("link", { name: /Delivery|التوصيل/u }),
  ).toHaveCount(0);
});
