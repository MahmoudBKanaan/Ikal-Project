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

test("updates the existing scoped menu-item price without creating an overlapping record", async ({
  page,
}) => {
  await signInThroughCanonicalOidc(page);
  await openFirstMenuItemEditor(page);

  await expect(
    page.getByRole("heading", { name: /Edit price|تعديل السعر/u }),
  ).toBeVisible();
  const priceInput = page.getByLabel(/^(Price|السعر)$/u);
  const currentPrice = Number(await priceInput.inputValue());
  const nextPrice = currentPrice === 26.5 ? "26.00" : "26.50";
  await priceInput.fill(nextPrice);

  const updatePromise = page.waitForResponse((response) => {
    const url = new URL(response.url());
    return (
      response.request().method() === "PATCH" &&
      /\/api\/v1\/menu\/items\/prices\/[^/]+$/u.test(url.pathname)
    );
  });
  const persistedReadPromise = page.waitForResponse((response) => {
    const url = new URL(response.url());
    return (
      response.request().method() === "GET" &&
      /\/api\/v1\/menu\/items\/[^/]+\/prices$/u.test(url.pathname) &&
      response.ok()
    );
  });
  await page
    .getByRole("button", { name: /^(Update price|تحديث السعر)$/u })
    .click();
  const update = await updatePromise;
  const envelope = (await update.json()) as {
    readonly data?: { readonly price?: unknown };
    readonly error?: unknown;
  };
  expect(
    update.ok(),
    `Menu-item price update failed: ${safeResponseReference(update)} ${JSON.stringify(envelope.error)}`,
  ).toBe(true);
  expect(Number(envelope.data?.price)).toBe(Number(nextPrice));
  await expect(
    page.getByText(/^(Price updated\.|تم تحديث السعر\.)$/u),
  ).toBeVisible();
  const persistedRead = await persistedReadPromise;
  const persistedEnvelope = (await persistedRead.json()) as {
    readonly data?: {
      readonly content?: readonly [{ readonly price?: unknown }];
    };
  };
  expect(Number(persistedEnvelope.data?.content?.[0]?.price)).toBe(
    Number(nextPrice),
  );
  await expect
    .poll(async () => Number(await priceInput.inputValue()))
    .toBe(Number(nextPrice));
});
