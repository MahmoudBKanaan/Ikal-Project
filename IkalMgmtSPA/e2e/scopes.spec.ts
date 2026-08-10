import { expect, test } from "@playwright/test";

test("disabled Permission Scopes route fails closed on direct URL and refresh", async ({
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
  await page.goto("/security/scopes");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(/\/security\/scopes$/u);
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.scopes",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});

test("Permission Scopes has no dead navigation entry while disabled", async ({
  page,
}) => {
  await page.goto("/");
  await expect(
    page.getByRole("link", { name: /Permission scopes|نطاقات الصلاحيات/u }),
  ).toHaveCount(0);
});
