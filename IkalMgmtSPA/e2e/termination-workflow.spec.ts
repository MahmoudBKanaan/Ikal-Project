import { expect, test } from "@playwright/test";

const employeeId = "00000000-0000-4000-8000-000000000001";

test("disabled Termination Workflow fails closed on direct URL and refresh", async ({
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

  await page.goto(`/hr/terminations/${employeeId}`);
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("button", { name: /terminat|إنهاء/iu }),
  ).toHaveCount(0);

  await page.reload();
  await expect(page).toHaveURL(
    new RegExp(`/hr/terminations/${employeeId}$`, "u"),
  );
  expect(requests).toEqual([]);
  expect(
    await page.evaluate(() => ({
      local: Object.keys(localStorage),
      session: Object.keys(sessionStorage),
    })),
  ).toEqual({ local: [], session: [] });
});

test("invalid Termination Workflow employee ID is safely unavailable", async ({
  page,
}) => {
  await page.goto("/hr/terminations/not-an-id");
  await expect(page.getByRole("alert")).toHaveText(
    /Page unavailable|هذه الصفحة غير متاحة/u,
  );
});
