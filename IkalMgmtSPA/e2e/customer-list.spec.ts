import { expect, test } from "@playwright/test";

test("disabled Customer List direct URL and refresh fail closed", async ({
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
  await page.goto("/customers");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(page).toHaveURL(/\/customers$/u);
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.customer-list",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
  expect(new URL(page.url()).search).toBe("");
});

test("Customer List has no navigation entry before activation", async ({
  page,
}) => {
  await page.goto("/");
  await expect(
    page.getByRole("link", { name: /Customers|العملاء/u }),
  ).toHaveCount(0);
});
