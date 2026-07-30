import { expect, test } from "@playwright/test";

const path = "/customers/00000000-0000-4000-8000-000000000001";

test("disabled Customer Detail direct URL and refresh fail closed", async ({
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
  await page.goto(path);
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(page).toHaveURL(new RegExp(`${path}$`, "u"));
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.customer-detail",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});
