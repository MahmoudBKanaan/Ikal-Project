import { expect, test } from "@playwright/test";

test("quarantined /auth/otp is not an IFM operational screen", async ({
  page,
}) => {
  await page.goto("/auth/otp");
  await expect(
    page.getByRole("heading", {
      name: /WhatsApp verification|التحقق عبر واتساب/u,
    }),
  ).toHaveCount(0);
  await expect(page.getByRole("alert")).toContainText(
    /unavailable|غير متاحة|not found|غير موجودة/iu,
  );
});
