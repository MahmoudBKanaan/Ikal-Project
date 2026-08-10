# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: visual-regression.spec.ts >> X-017 visual regression — principal shell states (offline-capable) >> public shell chrome on brands list
- Location: e2e\visual-regression.spec.ts:123:3

# Error details

```
Error: A snapshot doesn't exist at D:\Downloads\Ikal Project\IkalFoodsSPA\e2e\visual-regression.spec.ts-snapshots\shell-public-header-mobile-chromium-win32.png, writing actual.
```

```
Error: A snapshot doesn't exist at D:\Downloads\Ikal Project\IkalFoodsSPA\e2e\visual-regression.spec.ts-snapshots\shell-public-bottom-nav-mobile-chromium-win32.png, writing actual.
```

# Page snapshot

```yaml
- generic [ref=e2]:
  - link "تخطي إلى المحتوى الرئيسي" [ref=e3] [cursor=pointer]:
    - /url: "#main-content"
  - generic [ref=e4]:
    - banner [ref=e5]:
      - link "الانتقال إلى الرئيسية" [ref=e6] [cursor=pointer]:
        - /url: /
        - img "إكال للأغذية" [ref=e7]
      - generic [ref=e8]:
        - button "التبديل إلى English" [ref=e9] [cursor=pointer]:
          - generic [ref=e10]: language
          - generic [ref=e11]: English
        - button "عرض المزيد من الوجهات" [ref=e12] [cursor=pointer]:
          - generic [ref=e13]: more_horiz
          - generic [ref=e14]: المزيد
    - main [ref=e16]:
      - heading "العلامات التجارية" [level=1] [ref=e18]
      - alert [ref=e19]:
        - generic [ref=e20]:
          - generic [ref=e21]: error
          - heading "هذا المحتوى غير متاح حالياً." [level=2] [ref=e22]
        - paragraph [ref=e23]: تعذر تحميل المحتوى. حاول مرة أخرى.
        - button "إعادة المحاولة" [ref=e24] [cursor=pointer]
    - contentinfo [ref=e27]:
      - navigation "روابط المزيد" [ref=e28]:
        - link "عن إكال" [ref=e29] [cursor=pointer]:
          - /url: /about
        - link "الخدمات" [ref=e30] [cursor=pointer]:
          - /url: /services
        - link "الأسئلة الشائعة" [ref=e31] [cursor=pointer]:
          - /url: /faq
        - link "سياسة الخصوصية" [ref=e32] [cursor=pointer]:
          - /url: /privacy
        - link "الشروط والأحكام" [ref=e33] [cursor=pointer]:
          - /url: /terms
    - navigation "التنقل الرئيسي" [ref=e34]:
      - link "الرئيسية" [ref=e35] [cursor=pointer]:
        - /url: /
        - generic [ref=e36]: business
      - link "العلامات التجارية" [ref=e38] [cursor=pointer]:
        - /url: /brands
        - generic [ref=e39]: storefront
      - link "الوظائف" [ref=e41] [cursor=pointer]:
        - /url: /careers
        - generic [ref=e42]: work
      - link "تواصل معنا" [ref=e44] [cursor=pointer]:
        - /url: /contact
        - generic [ref=e45]: contact_page
      - button "المزيد" [ref=e47] [cursor=pointer]:
        - generic [ref=e48]: more_horiz
  - button "Open Tanstack query devtools" [ref=e100] [cursor=pointer]
  - complementary "Local API diagnostics" [ref=e149]:
    - button "API diagnostics (4)" [ref=e150] [cursor=pointer]
```

# Test source

```ts
  36  |   maxDiffPixelRatio: 0.03,
  37  |   fullPage: true,
  38  | };
  39  | 
  40  | async function settle(page: Page): Promise<void> {
  41  |   await page.waitForLoadState('networkidle').catch(() => undefined);
  42  |   // Allow fonts/layout to stabilize for M3 hybrid surfaces.
  43  |   await page.waitForTimeout(200);
  44  | }
  45  | 
  46  | async function captureRoute(
  47  |   page: Page,
  48  |   name: string,
  49  |   path: string,
  50  | ): Promise<void> {
  51  |   await page.goto(path);
  52  |   await settle(page);
  53  |   await expect(page).toHaveScreenshot(`route-${name}.png`, screenshotOptions);
  54  | }
  55  | 
  56  | test.describe('X-017 visual regression — M3 hybrid design-system states', () => {
  57  |   test.use({ viewport: VIEWPORT });
  58  |   test.setTimeout(120_000);
  59  | 
  60  |   test('design-system gallery principal surfaces', async ({ page }) => {
  61  |     await page.goto('/__design-system');
  62  |     await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
  63  |       timeout: 15_000,
  64  |     });
  65  |     await settle(page);
  66  |     await expect(page).toHaveScreenshot('state-design-system-full.png', screenshotOptions);
  67  | 
  68  |     // Principal M3 hybrid sections — crop via element screenshots when present.
  69  |     const sections = [
  70  |       { heading: /Live token inventory/i, file: 'state-tokens.png' },
  71  |       { heading: /Typography|Type scale/i, file: 'state-typography.png' },
  72  |       { heading: /Buttons|Actions/i, file: 'state-actions.png' },
  73  |       { heading: /Fields|Forms/i, file: 'state-fields.png' },
  74  |       { heading: /State panels|States/i, file: 'state-panels.png' },
  75  |     ] as const;
  76  | 
  77  |     for (const section of sections) {
  78  |       const heading = page.getByRole('heading', { name: section.heading }).first();
  79  |       if (!(await heading.isVisible().catch(() => false))) continue;
  80  |       const container = heading.locator('xpath=ancestor::section[1]');
  81  |       if (await container.count()) {
  82  |         await container.scrollIntoViewIfNeeded();
  83  |         await expect(container).toHaveScreenshot(section.file, {
  84  |           animations: 'disabled',
  85  |           maxDiffPixelRatio: 0.04,
  86  |         });
  87  |       }
  88  |     }
  89  |   });
  90  | 
  91  |   test('design-system RTL direction stress', async ({ page }) => {
  92  |     await page.goto('/__design-system');
  93  |     await expect(page.getByRole('heading', { name: /Ikal Heritage Premium/i })).toBeVisible({
  94  |       timeout: 15_000,
  95  |     });
  96  |     await page.evaluate(() => {
  97  |       document.documentElement.lang = 'ar';
  98  |       document.documentElement.dir = 'rtl';
  99  |     });
  100 |     await settle(page);
  101 |     await expect(page).toHaveScreenshot('state-design-system-rtl.png', {
  102 |       ...screenshotOptions,
  103 |       fullPage: false,
  104 |     });
  105 |   });
  106 | });
  107 | 
  108 | test.describe('X-017 visual regression — retained public routes', () => {
  109 |   test.use({ viewport: VIEWPORT });
  110 |   test.setTimeout(240_000);
  111 | 
  112 |   for (const route of RETAINED_ROUTES) {
  113 |     test(`${route.id} ${route.path}`, async ({ page, request }) => {
  114 |       test.skip(!(await backendReady(request)), 'Local backend not ready for route visual baselines');
  115 |       await captureRoute(page, route.name, route.path);
  116 |     });
  117 |   }
  118 | });
  119 | 
  120 | test.describe('X-017 visual regression — principal shell states (offline-capable)', () => {
  121 |   test.use({ viewport: VIEWPORT });
  122 | 
  123 |   test('public shell chrome on brands list', async ({ page }) => {
  124 |     await page.goto('/brands');
  125 |     await settle(page);
  126 |     await expect(page.locator('[data-shell="public"]')).toBeVisible();
  127 |     const header = page.locator('.public-header');
  128 |     const nav = page.locator('.public-bottom-nav');
  129 |     if (await header.isVisible().catch(() => false)) {
  130 |       await expect(header).toHaveScreenshot('shell-public-header.png', {
  131 |         animations: 'disabled',
  132 |         maxDiffPixelRatio: 0.04,
  133 |       });
  134 |     }
  135 |     if (await nav.isVisible().catch(() => false)) {
> 136 |       await expect(nav).toHaveScreenshot('shell-public-bottom-nav.png', {
      |       ^ Error: A snapshot doesn't exist at D:\Downloads\Ikal Project\IkalFoodsSPA\e2e\visual-regression.spec.ts-snapshots\shell-public-bottom-nav-mobile-chromium-win32.png, writing actual.
  137 |         animations: 'disabled',
  138 |         maxDiffPixelRatio: 0.04,
  139 |       });
  140 |     }
  141 |   });
  142 | 
  143 |   test('application shell chrome on apply route', async ({ page }) => {
  144 |     await page.goto(`/careers/${SAMPLE_JOB_ID}/apply`);
  145 |     await settle(page);
  146 |     await expect(page.locator('[data-shell="application"]')).toBeVisible({ timeout: 20_000 });
  147 |     const header = page.locator('.focused-header');
  148 |     await expect(header).toBeVisible();
  149 |     await expect(header).toHaveScreenshot('shell-application-header.png', {
  150 |       animations: 'disabled',
  151 |       maxDiffPixelRatio: 0.04,
  152 |     });
  153 |   });
  154 | });
  155 | 
```