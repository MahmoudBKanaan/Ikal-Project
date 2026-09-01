import { expect, test, type Page, type Response } from "@playwright/test";

const browserOrigin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
const adminUsername =
  process.env.IKAL_DEV_ADMIN_USERNAME ?? "dev.admin@ikal.test";
const adminPassword = process.env.IKAL_DEV_ADMIN_PASSWORD;

function safeResponseReference(response: Response): string {
  const requestId = response.headers()["x-request-id"] ?? "unavailable";
  const correlationId = response.headers()["x-correlation-id"] ?? "unavailable";
  return `status=${String(response.status())}, requestId=${requestId}, correlationId=${correlationId}`;
}

async function signInThroughCanonicalOidc(page: Page): Promise<void> {
  expect(
    adminPassword,
    "Set IKAL_DEV_ADMIN_PASSWORD for the seeded Keycloak development administrator",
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
  await page.waitForURL((url) => url.origin === new URL(browserOrigin).origin);
  await page.waitForURL(/\/dashboard(?:\?|$)/u);
  await page.waitForLoadState("networkidle");
}

async function openFirstMenuItemEditor(page: Page): Promise<void> {
  const scopeToggle = page
    .getByRole("button", { name: /Scope|النطاق/iu })
    .first();
  if ((await scopeToggle.getAttribute("aria-expanded")) !== "true") {
    await scopeToggle.click();
  }
  await page
    .getByRole("link", { name: /^(Brand selector|اختيار العلامة)$/u })
    .click();
  await page.waitForURL(/\/scope\/brands(?:\?|$)/u);
  const brand = page.locator("button.brand-card").first();
  await expect(brand).toBeVisible();
  await brand.click();

  const operationsToggle = page
    .getByRole("button", { name: /Operations|العمليات/iu })
    .first();
  if ((await operationsToggle.getAttribute("aria-expanded")) !== "true") {
    await operationsToggle.click();
  }
  await page
    .getByRole("link", { name: /^(Menus|القوائم)$/u })
    .first()
    .click();
  await page.waitForURL(/\/menus(?:\?|$)/u);
  const menuDetailLink = page
    .getByRole("link", { name: /View detail|عرض التفاصيل/u })
    .first();
  await expect(menuDetailLink).toBeVisible();
  await menuDetailLink.click();

  const items = page.locator('section[aria-labelledby="menu-items-title"]');
  const itemLink = items.getByRole("link").first();
  await expect(itemLink).toBeVisible();
  await itemLink.click();
  await expect(
    page.getByRole("heading", {
      name: /Edit menu item|تعديل عنصر القائمة/u,
    }),
  ).toBeVisible();
}

test("edits and persists menu item calories through the Management SPA", async ({
  page,
}) => {
  await signInThroughCanonicalOidc(page);
  await openFirstMenuItemEditor(page);

  await expect(page.locator('select[name="menuCategoryId"]')).not.toHaveValue(
    "",
  );
  const caloriesInput = page.locator('input[name="caloriesKcal"]');
  const currentCalories = Number(await caloriesInput.inputValue());
  const nextCalories = currentCalories === 321 ? 322 : 321;
  await caloriesInput.fill(String(nextCalories));

  const itemUpdatePromise = page.waitForResponse((response) => {
    const url = new URL(response.url());
    return (
      response.request().method() === "PATCH" &&
      /\/api\/v1\/menu\/items\/[^/]+$/u.test(url.pathname)
    );
  });
  await page
    .getByRole("button", { name: /^(Save changes|حفظ التغييرات)$/u })
    .click();
  const itemUpdate = await itemUpdatePromise;
  const updateEnvelope = (await itemUpdate.json()) as {
    readonly data?: { readonly caloriesKcal?: unknown };
    readonly error?: unknown;
  };
  expect(
    itemUpdate.ok(),
    `Menu item calories update failed: ${safeResponseReference(itemUpdate)} ${JSON.stringify(updateEnvelope.error)}`,
  ).toBe(true);
  expect(updateEnvelope.data?.caloriesKcal).toBe(nextCalories);
  await expect(
    page.getByText(
      /Item changes were saved successfully|تم حفظ تغييرات العنصر بنجاح/u,
    ),
  ).toBeVisible();
  await expect(caloriesInput).toHaveValue(String(nextCalories));
});
