import { expect, test } from "@playwright/test";

import { installIsolatedAuthApiRoutes } from "./helpers/isolated-auth-api-routes";

test.beforeEach(async ({ page }) => {
  await installIsolatedAuthApiRoutes(page);
});

test("legacy /auth/forgot-password redirects to canonical password reset", async ({
  page,
}) => {
  await page.goto("/auth/forgot-password");
  await expect(page).toHaveURL(/\/auth\/password-reset$/u);
  await expect(
    page.getByRole("heading", {
      name: /Password reset|إعادة تعيين كلمة المرور/u,
    }),
  ).toBeVisible();
});

test("password reset supports public direct navigation and refresh", async ({
  page,
}) => {
  await page.goto("/auth/password-reset");
  await expect(
    page.getByRole("heading", {
      name: /Password reset|إعادة تعيين كلمة المرور/u,
    }),
  ).toBeVisible();
  await expect(page.locator(".desktop-sidebar")).toHaveCount(0);
  await page.reload();
  await expect(page).toHaveURL(/\/auth\/password-reset$/u);
});

test("password reset completes the primary path without URL secrets", async ({
  page,
}) => {
  await page.goto("/auth/password-reset");
  await page
    .getByLabel(/Email address|البريد الإلكتروني/u)
    .fill("reset@example.invalid");
  await page
    .getByRole("button", {
      name: /Send recovery instructions|إرسال تعليمات الاستعادة/u,
    })
    .click();
  await page
    .getByLabel(/Recovery token|رمز الاستعادة/u)
    .fill("TEST_RESET_TOKEN");
  await page.getByRole("button", { name: /Continue|متابعة/u }).click();
  await page
    .getByLabel(/^New password$|^كلمة المرور الجديدة$/u)
    .fill("TEST_PASSWORD");
  await page
    .getByLabel(/Confirm password|تأكيد كلمة المرور/u)
    .fill("TEST_PASSWORD");
  await page
    .getByRole("button", { name: /Update password|تحديث كلمة المرور/u })
    .click();
  await expect(
    page
      .getByRole("region", { name: /Secure authentication|المصادقة الآمنة/u })
      .getByRole("status"),
  ).toContainText(/Password updated|تم تحديث كلمة المرور/u);
  expect(page.url()).not.toContain("TEST_RESET_TOKEN");
  expect(page.url()).not.toContain("TEST_PASSWORD");
});

for (const scenario of [
  {
    name: "denied access",
    email: "denied-reset@example.invalid",
    expected: /Recovery is unavailable|طلب الاستعادة غير متاح/u,
  },
  {
    name: "session expiry",
    email: "expired-reset@example.invalid",
    expected:
      /recovery service is currently unavailable|خدمة الاستعادة غير متاحة/u,
  },
  {
    name: "backend failure",
    email: "failure-reset@example.invalid",
    expected:
      /recovery service is currently unavailable|خدمة الاستعادة غير متاحة/u,
  },
]) {
  test(`password reset handles ${scenario.name}`, async ({ page }) => {
    await page.goto("/auth/password-reset");
    await page
      .getByLabel(/Email address|البريد الإلكتروني/u)
      .fill(scenario.email);
    await page
      .getByRole("button", {
        name: /Send recovery instructions|إرسال تعليمات الاستعادة/u,
      })
      .click();
    await expect(page.getByRole("alert")).toContainText(scenario.expected);
  });
}
