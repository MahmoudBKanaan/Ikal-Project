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
}

test("top-bar alerts use the authoritative aggregate and unresolved preview", async ({
  page,
}) => {
  const summaryResponsePromise = page.waitForResponse(
    (response) =>
      response.request().method() === "GET" &&
      new URL(response.url()).pathname === "/api/v1/dashboard",
  );
  await signInThroughCanonicalOidc(page);
  const summaryResponse = await summaryResponsePromise;
  expect(
    summaryResponse.ok(),
    `Dashboard summary failed: ${safeResponseReference(summaryResponse)}`,
  ).toBe(true);

  const trigger = page.getByRole("button", {
    name: /Alerts: \d+ unresolved|التنبيهات: \d+ غير محلول/u,
  });
  await expect(trigger).toBeVisible();

  const previewResponsePromise = page.waitForResponse((response) => {
    const url = new URL(response.url());
    return (
      response.request().method() === "GET" &&
      url.pathname === "/api/v1/audit/security-events/alerts"
    );
  });
  await trigger.click();
  const previewResponse = await previewResponsePromise;
  expect(
    previewResponse.ok(),
    `Alert preview failed: ${safeResponseReference(previewResponse)}`,
  ).toBe(true);
  expect(previewResponse.headers()["content-type"]).toContain(
    "application/json",
  );
  expect(previewResponse.headers()["access-control-allow-origin"]).toBe(
    browserOrigin,
  );
  const previewEnvelope = (await previewResponse.json()) as { data?: unknown };
  expect(
    Array.isArray(previewEnvelope.data),
    "The bounded alert preview must retain its array wire contract",
  ).toBe(true);

  const dialog = page.getByRole("dialog", {
    name: /Security alerts|تنبيهات الأمان/u,
  });
  await expect(dialog).toBeVisible();
  await expect(dialog.getByRole("alert")).toHaveCount(0);
  await expect(
    dialog.getByRole("link", {
      name: /View full security log|عرض سجل الأمان بالكامل/u,
    }),
  ).toHaveAttribute("href", "/audit/security-events");

  await page.keyboard.press("Escape");
  await expect(dialog).toBeHidden();
  await expect(trigger).toBeFocused();
});
