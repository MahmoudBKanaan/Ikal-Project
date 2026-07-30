import { expect, test } from "@playwright/test";

test("OTP uses the public shell on direct navigation and refresh", async ({
  page,
}) => {
  await page.goto("/auth/otp");
  await expect(
    page.getByRole("heading", {
      name: /WhatsApp verification|التحقق عبر واتساب/u,
    }),
  ).toBeVisible();
  await expect(page.locator(".desktop-sidebar")).toHaveCount(0);
  await page.reload();
  await expect(page).toHaveURL(/\/auth\/otp$/u);
});

test("OTP requests a challenge and rejects customer verification from IFM", async ({
  page,
}) => {
  await page.goto("/auth/otp");
  await page.getByLabel(/Saudi mobile|رقم الجوال السعودي/u).fill("0551234567");
  await page.getByRole("button", { name: /Send code|إرسال الرمز/u }).click();
  await page.getByLabel(/OTP code|رمز التحقق/u).fill("123456");
  await page.getByRole("button", { name: /Verify|تحقق/u }).click();
  await expect(page.getByRole("alert")).toContainText(
    /verification service is currently unavailable|خدمة التحقق غير متاحة/u,
  );
  expect(page.url()).not.toContain("123456");
  expect(await page.evaluate(() => Object.keys(localStorage))).toHaveLength(0);
});

for (const scenario of [
  ["0500000001", /Verification is unavailable|التحقق غير متاح/u],
  [
    "0500000002",
    /verification service is currently unavailable|خدمة التحقق غير متاحة/u,
  ],
  [
    "0500000003",
    /verification service is currently unavailable|خدمة التحقق غير متاحة/u,
  ],
] as const) {
  test(`OTP safely handles backend variant ${scenario[0]}`, async ({
    page,
  }) => {
    await page.goto("/auth/otp");
    await page.getByLabel(/Saudi mobile|رقم الجوال السعودي/u).fill(scenario[0]);
    await page.getByRole("button", { name: /Send code|إرسال الرمز/u }).click();
    await expect(page.getByRole("alert")).toContainText(scenario[1]);
  });
}
