import { expect, test } from "@playwright/test";

const id = "00000000-0000-4000-8000-000000000001";

test("disabled Hiring Post Editor fails closed on direct URL and refresh", async ({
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
  await page.goto(`/recruitment/jobs/${id}/edit`);
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await page.reload();
  await expect(page).toHaveURL(
    new RegExp(`/recruitment/jobs/${id}/edit$`, "u"),
  );
  expect(apiRequests).toEqual([]);
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
});

test("Hiring Post Editor rejects malformed direct identifiers", async ({
  page,
}) => {
  await page.goto("/recruitment/jobs/not-a-job/edit");
  await expect(page.getByRole("alert")).toHaveText("Page unavailable.");
});
