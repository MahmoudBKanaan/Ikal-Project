import { expect, test } from "@playwright/test";
test("disabled Brands Management route fails closed", async ({ page }) => {
  const requests: string[] = [];
  page.on("request", (request) => {
    if (
      ["fetch", "xhr"].includes(request.resourceType()) &&
      request.url().includes("/api/")
    )
      requests.push(request.url());
  });
  await page.goto("/brands");
  await expect(page.getByRole("alert")).toBeVisible();
  await page.reload();
  expect(requests).toEqual([]);
});
