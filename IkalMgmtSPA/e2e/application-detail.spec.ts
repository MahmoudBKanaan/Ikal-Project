import { expect, test } from "@playwright/test";

const id = "00000000-0000-4000-8000-000000000001";

test("disabled Application Detail fails closed on direct URL and refresh", async ({
  page,
}) => {
  const apiRequests: string[] = [];
  page.on("request", (request) => {
    if (
      ["fetch", "xhr"].includes(request.resourceType()) &&
      request.url().includes("/api/")
    )
      apiRequests.push(request.url());
  });
  await page.goto(`/recruitment/applications/${id}`);
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(
    new RegExp(`/recruitment/applications/${id}$`, "u"),
  );
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).toEqual([]);
});

test("Application Detail rejects malformed identifiers", async ({ page }) => {
  await page.goto("/recruitment/applications/not-an-id");
  await expect(page.getByRole("alert")).toHaveText("Page unavailable.");
});

test("disabled Application Detail is safe at a mobile viewport", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto(`/recruitment/applications/${id}`);
  await expect(page.getByRole("alert")).toBeVisible();
  expect(await page.evaluate(() => Object.keys(localStorage))).toEqual([]);
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});
