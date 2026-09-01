import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";

const foundationHeading = (page: Page) =>
  page.getByRole("heading", { name: "IFM application foundation" });

async function expectOrdersUnavailable(page: Page, name: RegExp | string) {
  const controls = page.getByRole("button", { name });
  for (let index = 0; index < (await controls.count()); index++) {
    await expect(controls.nth(index)).toBeDisabled();
  }
}

test("foundation renders without dead navigation", async ({ page }) => {
  await page.goto("/");

  await expect(foundationHeading(page)).toBeVisible({ timeout: 30_000 });
  await expectOrdersUnavailable(page, /Orders|الطلبات/u);
  await expect(page.locator("nav a")).toHaveCount(0);
});

test("language switch updates document semantics without exposing unavailable navigation", async ({
  page,
}) => {
  await page.goto("/");
  await expect(foundationHeading(page)).toBeVisible({ timeout: 30_000 });
  await expect(page.locator("html")).toHaveAttribute("lang", "ar");
  await expect(page.locator("html")).toHaveAttribute("dir", "rtl");
  await expectOrdersUnavailable(page, "الطلبات");

  await page.getByRole("button", { name: "العربية / English" }).click();

  await expect(page.locator("html")).toHaveAttribute("lang", "en");
  await expect(page.locator("html")).toHaveAttribute("dir", "ltr");
  await expectOrdersUnavailable(page, "Orders");
  await page.reload();
  await expect(page.locator("html")).toHaveAttribute("lang", "en");
  await expectOrdersUnavailable(page, "Orders");
});

test("reduced-motion preference removes nonessential animation duration", async ({
  page,
}) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/");
  await expect(foundationHeading(page)).toBeVisible({ timeout: 30_000 });
  const motion = await page.evaluate<{
    animationDuration: string;
    transitionDuration: string;
  }>(
    `(() => {
      const style = getComputedStyle(document.querySelector(".skip-link"));
      return {
        animationDuration: style.animationDuration,
        transitionDuration: style.transitionDuration
      };
    })()`,
  );
  expect(Number.parseFloat(motion.animationDuration)).toBeLessThanOrEqual(
    0.00001,
  );
  expect(Number.parseFloat(motion.transitionDuration)).toBeLessThanOrEqual(
    0.00001,
  );
});

test("@a11y foundation has no detectable accessibility violations", async ({
  page,
}) => {
  await page.goto("/");
  await expect(foundationHeading(page)).toBeVisible({ timeout: 30_000 });
  const results = await new AxeBuilder({ page }).analyze();

  expect(results.violations).toEqual([]);
});

test("skip navigation, mobile targets and reflow remain accessible", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/");
  await expect(foundationHeading(page)).toBeVisible({ timeout: 30_000 });
  await page.keyboard.press("Tab");
  await expect(
    page.getByRole("link", { name: /Skip to content|تخطَّ إلى المحتوى/u }),
  ).toBeFocused();
  const targets = page.locator(
    "button:visible, a:visible, input:visible, select:visible, textarea:visible",
  );
  const targetSizes: number[] = [];
  for (let index = 0; index < (await targets.count()); index++) {
    const box = await targets.nth(index).boundingBox();
    if (box !== null) targetSizes.push(box.height);
  }
  expect(targetSizes.every((height) => height >= 44)).toBe(true);
  const scrollWidth = await page.evaluate<number>(
    "document.documentElement.scrollWidth",
  );
  const clientWidth = await page.evaluate<number>(
    "document.documentElement.clientWidth",
  );
  const reflows = scrollWidth <= clientWidth;
  expect(reflows).toBe(true);
});

test("layout reflows at a 200-percent desktop-equivalent CSS viewport", async ({
  page,
}) => {
  // 640 CSS px is the effective layout viewport of a 1280 px desktop at 200% zoom.
  await page.setViewportSize({ width: 640, height: 720 });
  await page.goto("/");
  await expect(foundationHeading(page)).toBeVisible({ timeout: 30_000 });
  const scrollWidth = await page.evaluate<number>(
    "document.documentElement.scrollWidth",
  );
  const clientWidth = await page.evaluate<number>(
    "document.documentElement.clientWidth",
  );
  expect(scrollWidth <= clientWidth).toBe(true);
});

test("bilingual management fields pair on desktop and stack on mobile", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1024, height: 720 });
  await page.goto("/");
  await expect(foundationHeading(page)).toBeVisible({ timeout: 30_000 });
  await page.evaluate(
    `document.querySelector("main").insertAdjacentHTML(
      "beforeend",
      '<fieldset class="bilingual-field-group"><legend>Name</legend><div class="bilingual-field" dir="rtl" lang="ar"><textarea>النص العربي</textarea></div><div class="bilingual-field" dir="ltr" lang="en"><textarea>English text</textarea></div></fieldset>'
    )`,
  );
  const desktopColumns = await page.evaluate<string>(
    `getComputedStyle(document.querySelector(".bilingual-field-group")).gridTemplateColumns`,
  );
  expect(desktopColumns).toContain("repeat(2,");
  await expect(page.locator("textarea").nth(0)).toHaveValue("النص العربي");
  await expect(page.locator("textarea").nth(1)).toHaveValue("English text");

  await page.setViewportSize({ width: 390, height: 844 });
  const mobileColumns = await page.evaluate<string>(
    `getComputedStyle(document.querySelector(".bilingual-field-group")).gridTemplateColumns`,
  );
  expect(mobileColumns).not.toContain("repeat(2,");
});

test("long mixed-direction management values remain isolated without overflow", async ({
  page,
}) => {
  await page.setViewportSize({ width: 320, height: 720 });
  await page.goto("/");
  await expect(foundationHeading(page)).toBeVisible({ timeout: 30_000 });
  await page.evaluate(
    `document.querySelector("main").insertAdjacentHTML(
      "beforeend",
      '<div class="bidi-isolate" dir="auto" lang="ar">اسم عربي طويل جداً للاختبار — CODE-WITH-A-VERY-LONG-LABEL-123456789 550e8400-e29b-41d4-a716-446655440000 +966500000000 user.with.a.long.address@example.test ملف عربي طويل جداً ٢٠٢٦.pdf</div>'
    )`,
  );
  const dimensions = await page.evaluate<{
    clientWidth: number;
    scrollWidth: number;
  }>(
    `(() => {
      const element = document.querySelector(".bidi-isolate");
      return {
        clientWidth: element.clientWidth,
        scrollWidth: element.scrollWidth
      };
    })()`,
  );
  expect(dimensions.scrollWidth).toBeLessThanOrEqual(dimensions.clientWidth);
});
