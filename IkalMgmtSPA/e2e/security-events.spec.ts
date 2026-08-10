import { expect, test } from "@playwright/test";

test("disabled Security Events fails closed on direct URL and refresh", async ({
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

  await page.goto("/audit/security-events");
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(/\/audit\/security-events$/u);
  expect(requests).toEqual([]);
  expect(
    await page.evaluate(() => ({
      local: Object.keys(localStorage),
      session: Object.keys(sessionStorage),
    })),
  ).toEqual({ local: [], session: [] });
});

test.fixme("activated Security Events acceptance scenarios", async () => {
  // Happy path, denial, session expiry, and backend failure require activation.
});
