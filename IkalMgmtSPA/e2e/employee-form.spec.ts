import { expect, test } from "@playwright/test";

const id = "00000000-0000-4000-8000-000000000001";

test("disabled Employee Form fails closed on direct URL and refresh", async ({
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
  await page.goto(`/hr/employees/${id}/edit`);
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(new RegExp(`/hr/employees/${id}/edit$`, "u"));
  expect(requests).toEqual([]);
  expect(
    await page.evaluate(() => ({
      local: Object.keys(localStorage),
      session: Object.keys(sessionStorage),
    })),
  ).toEqual({ local: [], session: [] });
});

test("Employee Form rejects malformed IDs", async ({ page }) => {
  await page.goto("/hr/employees/not-an-id/edit");
  await expect(page.getByRole("alert")).toHaveText("Page unavailable.");
});
