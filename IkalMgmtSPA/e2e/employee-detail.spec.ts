import { expect, test } from "@playwright/test";

const id = "00000000-0000-4000-8000-000000000001";

test("disabled Employee Detail fails closed on direct URL and refresh", async ({
  page,
}) => {
  const requests: string[] = [];
  page.on("request", (request) => {
    if (
      ["fetch", "xhr"].includes(request.resourceType()) &&
      request.url().includes("/api/")
    )
      requests.push(request.url());
  });
  await page.goto(`/hr/employees/${id}`);
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(new RegExp(`/hr/employees/${id}$`, "u"));
  expect(requests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).toEqual([]);
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});

test("Employee Detail rejects malformed IDs", async ({ page }) => {
  await page.goto("/hr/employees/not-an-id");
  await expect(page.getByRole("alert")).toHaveText("Page unavailable.");
});

test("disabled Employee Detail is safe at mobile width", async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto(`/hr/employees/${id}`);
  await expect(page.getByRole("alert")).toBeVisible();
  expect(await page.evaluate(() => Object.keys(localStorage))).toEqual([]);
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});
