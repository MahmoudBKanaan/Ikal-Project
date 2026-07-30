import { expect, test } from "@playwright/test";

const path = "/menu/items/00000000-0000-4000-8000-000000000001/prices";

test("disabled Price Editor direct URL and refresh fail closed", async ({
  page,
}) => {
  const priceRequests: string[] = [];
  page.on("request", (request) => {
    if (
      ["fetch", "xhr"].includes(request.resourceType()) &&
      request.url().includes("/api/") &&
      request.url().includes("/menu/items/")
    ) {
      priceRequests.push(request.url());
    }
  });
  await page.goto(path);
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("heading", { name: /Price Editor|محرر الأسعار/u }),
  ).toHaveCount(0);
  await expect(page).toHaveURL(new RegExp(`${path}$`, "u"));
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
  expect(priceRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.price-editor",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});

test("invalid Price Editor item id is rejected", async ({ page }) => {
  await page.goto("/menu/items/not-an-id/prices");
  await expect(page.getByRole("alert")).toHaveText("Page unavailable.");
});
