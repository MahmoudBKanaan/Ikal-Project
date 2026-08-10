import { expect, test } from "@playwright/test";

test("disabled Storage Locations route fails closed without API or storage", async ({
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
  await page.goto("/storage-locations");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(/\/storage-locations$/u);
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.inventory",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});

test("Storage Locations has no MVP navigation entry", async ({ page }) => {
  await page.goto("/");
  await expect(
    page.getByRole("link", { name: /Storage Locations|مواقع التخزين/u }),
  ).toHaveCount(0);
});
