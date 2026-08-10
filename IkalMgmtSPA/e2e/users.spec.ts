import { expect, test } from "@playwright/test";

test("disabled Users route fails closed on direct URL and refresh", async ({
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
  await page.goto("/security/users");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(/\/security\/users$/u);
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.users",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});

test("Users has no dead navigation entry while disabled", async ({ page }) => {
  await page.goto("/");
  await expect(
    page.getByRole("link", { name: /Users|المستخدمون/u }),
  ).toHaveCount(0);
});
