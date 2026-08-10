import { expect, test } from "@playwright/test";

test("disabled Roles route fails closed on direct URL and refresh", async ({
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
  await page.goto("/security/roles");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(/\/security\/roles$/u);
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.roles",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});

test("Roles has no dead navigation entry while disabled", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByRole("link", { name: /Roles|الأدوار/u })).toHaveCount(
    0,
  );
});
