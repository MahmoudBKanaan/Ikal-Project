import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";

test("login supports direct navigation without collecting credentials", async ({
  page,
}) => {
  await page.goto("/auth/login");
  await expect(
    page.getByRole("heading", {
      name: /Management sign in|تسجيل الدخول إلى الإدارة/u,
    }),
  ).toBeVisible();
  await expect(page.getByRole("textbox")).toHaveCount(0);
  await expect(page.locator('input[type="password"]')).toHaveCount(0);
  await expect(
    page.getByRole("button", {
      name: /Continue to sign in|المتابعة إلى تسجيل الدخول/u,
    }),
  ).toBeVisible();
  await page.reload();
  await expect(page).toHaveURL(/\/auth\/login$/u);
});

test("@a11y login has no detectable accessibility violations", async ({
  page,
}) => {
  await page.goto("/auth/login");
  await expect(page.locator(".login-card")).toBeVisible();
  const results = await new AxeBuilder({ page }).analyze();
  expect(results.violations).toEqual([]);
});

test("renders explicit management authentication recovery states", async ({
  page,
}) => {
  await page.goto("/auth/session-revoked");
  await expect(
    page.getByText(/Your session was revoked|تم إلغاء الجلسة/u),
  ).toBeVisible();
  await page.goto("/auth/account-disabled");
  await expect(
    page.getByText(/This account is disabled|الحساب معطّل/u),
  ).toBeVisible();
  await page.goto("/auth/error");
  await expect(
    page.getByText(/Authentication failed|تعذرت المصادقة/u),
  ).toBeVisible();
});
