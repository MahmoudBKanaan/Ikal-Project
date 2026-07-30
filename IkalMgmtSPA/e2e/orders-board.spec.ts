import { expect, test } from "@playwright/test";

test("disabled Orders Board direct URL and refresh fail closed", async ({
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
  await page.goto("/orders");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(page).toHaveURL(/\/orders$/u);
  expect(apiRequests).toEqual([]);
});
