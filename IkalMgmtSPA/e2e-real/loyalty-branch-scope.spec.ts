import { expect, test, type Page, type Response } from "@playwright/test";

const browserOrigin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
const adminUsername =
  process.env.IKAL_DEV_ADMIN_USERNAME ?? "dev.admin@ikal.test";
const adminPassword = process.env.IKAL_DEV_ADMIN_PASSWORD;

async function signIn(page: Page): Promise<void> {
  expect(
    adminPassword,
    "Set IKAL_DEV_ADMIN_PASSWORD for the branch-scope Loyalty check",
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
  await expect(
    page.getByRole("heading", { name: /^(?:Dashboard|لوحة التحكم)$/u }),
  ).toBeVisible();
}

function loyaltyResponse(page: Page, suffix: string): Promise<Response> {
  return page.waitForResponse((response) =>
    new URL(response.url()).pathname.endsWith(suffix),
  );
}

test("loads Loyalty in a selected branch scope", async ({ page }) => {
  await signIn(page);
  await page.locator('a[href="/scope/outlets"]').first().click();
  await page.waitForURL(/\/scope\/outlets(?:\?|$)/u);
  const branch = page
    .getByRole("button", { name: /Select branch|استخدام نطاق الفرع/u })
    .first();
  await expect(branch).toBeVisible();
  await branch.click();
  await page.waitForURL(/\/dashboard(?:\?|$)/u);

  const rules = loyaltyResponse(page, "/api/v1/loyalty/rules");
  const tiers = loyaltyResponse(page, "/api/v1/loyalty/tiers");
  const customers = loyaltyResponse(page, "/api/v1/loyalty/customers");
  await page.locator('a[href="/marketing/loyalty"]').first().click();
  await page.waitForURL(/\/marketing\/loyalty(?:\?|$)/u);
  const responses = await Promise.all([rules, tiers, customers]);
  expect(
    responses.map((response) => response.status()),
    "Loyalty startup responses",
  ).toEqual([200, 200, 200]);

  await expect(
    page.getByRole("heading", { name: /Loyalty and wallet|الولاء والمحفظة/u }),
  ).toBeVisible();
  await expect(page.getByText("Loyalty data could not be loaded.")).toHaveCount(
    0,
  );
  await expect(
    page.getByText(/Versioned rules|إصدارات القواعد/u),
  ).toBeVisible();
});
