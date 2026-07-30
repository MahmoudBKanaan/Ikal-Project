import { expect, test } from "@playwright/test";

test("disabled Modifier Editor direct URL and refresh fail closed", async ({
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
  await page.goto("/menu/modifiers");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("heading", { name: /Modifier Editor|محرر الإضافات/u }),
  ).toHaveCount(0);
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.modifier-editor",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
  await expect(page).toHaveURL(/\/menu\/modifiers$/u);
});
