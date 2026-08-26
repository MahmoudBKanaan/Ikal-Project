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
  await expect(
    page.getByRole("heading", { name: /^(Dashboard|لوحة التحكم)$/u }),
  ).toBeVisible();
  await page.waitForLoadState("networkidle");
}

test("edit menu item uploads a private image and saves calories from the Management SPA origin", async ({
  page,
}) => {
  await signInThroughCanonicalOidc(page);
  await page
    .getByRole("link", { name: /^(Brand selector|اختيار العلامة)$/u })
    .click();
  await page.waitForURL(/\/scope\/brands(?:\?|$)/u);
  const brand = page.locator("button.brand-card").first();
  await expect(brand).toBeVisible();
  await brand.click();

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
  await expect(
    page.getByText(/Linked catalogue product|منتج الكتالوج/u),
  ).toHaveCount(0);
  await expect(page.getByText(/SKU \/ product variant|وحدة SKU/u)).toHaveCount(
    0,
  );
  await expect(
    page.getByRole("heading", { name: /Allergens|مسببات الحساسية/u }),
  ).toHaveCount(0);
  await expect(
    page.getByRole("heading", {
      name: /Options configuration|تهيئة الخيارات/u,
    }),
  ).toHaveCount(0);
  await expect(
    page.getByRole("heading", { name: /Add price|إضافة سعر/u }),
  ).toBeVisible();

  const optionsHeading = page.getByRole("heading", {
    name: /Modifiers and specifications|الإضافات والمواصفات/u,
  });
  const finalSave = page.getByRole("button", {
    name: /^(Save changes|حفظ التغييرات)$/u,
  });
  await expect(optionsHeading).toBeVisible();
  await expect(finalSave).toBeVisible();
  const optionsBox = await optionsHeading.boundingBox();
  const saveBox = await finalSave.boundingBox();
  expect(optionsBox).not.toBeNull();
  expect(saveBox).not.toBeNull();
  expect(optionsBox?.y ?? Number.POSITIVE_INFINITY).toBeLessThan(
    saveBox?.y ?? Number.NEGATIVE_INFINITY,
  );
  await expect(
    page.getByRole("button", { name: /Clarify item|توضيح العنصر/u }),
  ).toHaveClass(/item-clarify-action/u);

  const storagePutPromise = page.waitForResponse(
    (response) =>
      response.request().method() === "PUT" &&
      new URL(response.url()).port === "10000",
  );
  const completionPromise = page.waitForResponse((response) => {
    const url = new URL(response.url());
    return (
      response.request().method() === "POST" &&
      /\/api\/v1\/files\/upload-requests\/[^/]+\/complete$/u.test(url.pathname)
    );
  });

  await page.locator('input[type="file"]').setInputFiles({
    name: "menu-item.png",
    mimeType: "image/png",
    buffer: Buffer.from(
      "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
      "base64",
    ),
  });
  const storagePut = await storagePutPromise;
  expect(
    storagePut.ok(),
    `Private image upload failed: ${safeResponseReference(storagePut)}`,
  ).toBe(true);
  expect(storagePut.headers()["access-control-allow-origin"]).toBe(
    browserOrigin,
  );

  const completion = await completionPromise;
  expect(
    completion.ok(),
    `Image completion failed: ${safeResponseReference(completion)}`,
  ).toBe(true);
  await expect(page.locator('[data-file-state="clean-active"]')).toBeVisible();
  await expect(
    page
      .getByRole("alert")
      .filter({ hasText: /Image upload failed|تعذر رفع الصورة/u }),
  ).toHaveCount(0);

  // Clear the intentionally unsaved image selection so this save validates the
  // calories workflow independently of image assignment.
  await page
    .getByRole("button", { name: /Deactivate image|إلغاء تفعيل الصورة/u })
    .click();
  await expect(page.locator('select[name="menuCategoryId"]')).not.toHaveValue(
    "",
  );
  const caloriesInput = page.locator('input[name="caloriesKcal"]');
  await caloriesInput.fill("321");
  const itemUpdatePromise = page.waitForResponse((response) => {
    const url = new URL(response.url());
    return (
      response.request().method() === "PATCH" &&
      /\/api\/v1\/menu\/items\/[^/]+$/u.test(url.pathname)
    );
  });
  await finalSave.click();
  const itemUpdate = await itemUpdatePromise;
  const updateEnvelope = (await itemUpdate.json()) as {
    readonly data?: { readonly caloriesKcal?: unknown };
    readonly error?: unknown;
  };
  expect(
    itemUpdate.ok(),
    `Menu item calories update failed: ${safeResponseReference(itemUpdate)} ${JSON.stringify(updateEnvelope.error)}`,
  ).toBe(true);
  expect(updateEnvelope.data?.caloriesKcal).toBe(321);
  await expect(
    page.getByText(
      /Item changes were saved successfully|تم حفظ تغييرات العنصر بنجاح/u,
    ),
  ).toBeVisible();

  await expect(caloriesInput).toHaveValue("321");
});
