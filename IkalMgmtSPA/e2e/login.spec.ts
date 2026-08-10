import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";

test("login supports direct navigation and refresh", async ({ page }) => {
  await page.goto("/auth/login");
  await expect(
    page.getByRole("heading", {
      name: /Management sign in|تسجيل الدخول إلى الإدارة/u,
    }),
  ).toBeVisible();
  await expect(page.locator(".desktop-sidebar")).toHaveCount(0);
  await page.reload();
  await expect(page).toHaveURL(/\/auth\/login$/u);
  await expect(
    page.getByLabel(/Email address|البريد الإلكتروني/u),
  ).toBeVisible();
});

test("@a11y login has no detectable accessibility violations", async ({
  page,
}) => {
  await page.goto("/auth/login");
  await expect(page.locator(".login-card")).toBeVisible();
  const results = await new AxeBuilder({ page }).analyze();
  expect(results.violations).toEqual([]);
});

test("login happy path leaves no submitted data in URL or storage", async ({
  page,
}) => {
  await page.goto("/auth/login");
  await page
    .getByLabel(/Email or Saudi mobile|البريد الإلكتروني أو رقم الجوال/u)
    .fill("ifm-test@example.invalid");
  await page.getByLabel(/Password|كلمة المرور/u).fill("TEST_ONLY_VALUE");
  await page.getByRole("button", { name: /Sign in|تسجيل الدخول/u }).click();
  await expect(
    page.getByRole("heading", { name: "IFM application foundation" }),
  ).toBeVisible();
  expect(page.url()).not.toContain("ifm-test");
  expect(page.url()).not.toContain("TEST_ONLY_VALUE");
  expect(
    await page.evaluate(() => ({
      localKeys: Object.keys(localStorage),
      sessionKeys: Object.keys(sessionStorage),
    })),
  ).toEqual({ localKeys: [], sessionKeys: [] });
  await expect(page.getByLabel(/Password|كلمة المرور/u)).toHaveCount(0);
});

for (const scenario of [
  {
    name: "denied access",
    identifier: "denied@example.invalid",
    expected: /Sign in is unavailable|تسجيل الدخول غير متاح/u,
  },
  {
    name: "session expiry",
    identifier: "expired@example.invalid",
    expected: /Sign in could not be completed|تعذر تسجيل الدخول/u,
  },
  {
    name: "backend failure",
    identifier: "failure@example.invalid",
    expected:
      /sign-in service is currently unavailable|خدمة تسجيل الدخول غير متاحة/u,
  },
]) {
  test(`login handles ${scenario.name} safely`, async ({ page }) => {
    await page.goto("/auth/login");
    await page
      .getByLabel(/Email or Saudi mobile|البريد الإلكتروني أو رقم الجوال/u)
      .fill(scenario.identifier);
    await page.getByLabel(/Password|كلمة المرور/u).fill("TEST_ONLY_VALUE");
    await page.getByRole("button", { name: /Sign in|تسجيل الدخول/u }).click();
    await expect(page.getByRole("alert")).toContainText(scenario.expected, {
      timeout: 15_000,
    });
  });
}
