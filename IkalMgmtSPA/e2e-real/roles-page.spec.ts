import { expect, test } from "@playwright/test";

const browserOrigin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
const adminUsername =
  process.env.IKAL_DEV_ADMIN_USERNAME ?? "dev.admin@ikal.test";
const adminPassword = process.env.IKAL_DEV_ADMIN_PASSWORD;

test("Roles page renders the real paginated role service response", async ({
  page,
}) => {
  expect(
    adminPassword,
    "Set IKAL_DEV_ADMIN_PASSWORD for Roles page verification",
  ).toBeTruthy();
  await page.goto(`${browserOrigin}/auth/login`);
  await page
    .getByRole("button", {
      name: /Continue to sign in|المتابعة إلى تسجيل الدخول/u,
    })
    .click();
  await page.waitForURL(/\/realms\/ikal-dev\/protocol\/openid-connect\/auth/u);
  await page.locator("#username").fill(adminUsername);
  await page.locator("#password").fill(adminPassword ?? "");
  await page.locator("#kc-login").click();
  await page.waitForURL(
    (url) => url.origin === browserOrigin && url.pathname === "/dashboard",
  );

  await page.goto("/security/roles");
  await page.waitForURL((url) => url.pathname === "/security/roles");
  await expect(
    page.getByRole("heading", { name: /Role directory|دليل الأدوار/u }),
  ).toBeVisible();
  await expect(page.locator(".roles-list > li").first()).toBeVisible();
  await expect(
    page.getByText(/Role service is unavailable|خدمة الأدوار غير متاحة/u),
  ).toHaveCount(0);
});
