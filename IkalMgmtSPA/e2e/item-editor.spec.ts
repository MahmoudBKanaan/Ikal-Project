import { expect, test } from "@playwright/test";

const path = "/menu/items/00000000-0000-4000-8000-000000000001/edit";

test("disabled Item Editor direct URL and refresh fail closed", async ({
  page,
}) => {
  await page.goto(path);
  await expect(page.getByRole("alert")).toHaveText(
    /This page is unavailable|هذه الصفحة غير متاحة/u,
  );
  await expect(
    page.getByRole("heading", { name: /Edit menu item|تعديل عنصر القائمة/u }),
  ).toHaveCount(0);
  await expect(page).toHaveURL(new RegExp(`${path}$`, "u"));
  expect(await page.evaluate(() => Object.keys(localStorage))).not.toContain(
    "ikal-ifm.item-editor",
  );
  expect(await page.evaluate(() => Object.keys(sessionStorage))).toEqual([]);
  await page.reload();
  await expect(page.getByRole("alert")).toBeVisible();
});

test("invalid Item Editor identifier is rejected before feature access", async ({
  page,
}) => {
  await page.goto("/menu/items/not-an-id/edit");
  await expect(page.getByRole("alert")).toHaveText("Page unavailable.");
});
