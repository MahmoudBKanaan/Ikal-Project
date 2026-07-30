import { expect, test } from "@playwright/test";

test("disabled Order Detail direct URL and refresh fail closed", async ({
  page,
}) => {
  const apiRequests: string[] = [];
  page.on("request", (request) => {
    if (
      ["fetch", "xhr"].includes(request.resourceType()) &&
      new URL(request.url()).pathname.startsWith("/api/")
    ) {
      apiRequests.push(request.url());
    }
  });
  await page.goto("/orders/00000000-0000-4000-8000-000000000001");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
  expect(apiRequests).toEqual([]);
});

test("invalid Order Detail identifier is safely unavailable", async ({
  page,
}) => {
  const apiRequests: string[] = [];
  page.on("request", (request) => {
    if (
      ["fetch", "xhr"].includes(request.resourceType()) &&
      new URL(request.url()).pathname.startsWith("/api/")
    ) {
      apiRequests.push(request.url());
    }
  });
  await page.goto("/orders/not-an-order-id");
  await expect(page.getByRole("alert")).toHaveText("Page unavailable.");
  expect(apiRequests).toEqual([]);
});
