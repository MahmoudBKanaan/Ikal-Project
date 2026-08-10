# Instructions

- Following Playwright test failed.
- Explain why, be concise, respect Playwright best practices.
- Provide a snippet of code with the fix, if possible.

# Test info

- Name: routes-shells.spec.ts >> new routes start at the top and browser back restores the previous scroll position
- Location: e2e\routes-shells.spec.ts:60:1

# Error details

```
Error: expect(received).toBeGreaterThan(expected)

Expected: > 800
Received:   0

Call Log:
- Timeout 5000ms exceeded while waiting on the predicate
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
      - region [ref=e17]:
        - heading "????? ?????? ???????? ??????? ??????." [active] [level=1] [ref=e19]
      - region [ref=e20]:
        - heading "العلامات التجارية" [level=2] [ref=e21]
        - generic [ref=e22]:
          - article [ref=e23]:
            - generic [ref=e24]: storefront
            - generic [ref=e27]:
              - heading "تشيزي بال" [level=3] [ref=e28]
              - generic [ref=e29]:
                - generic [ref=e30]: restaurant
                - generic [ref=e32]:
                  - generic [ref=e33]: info
                  - generic [ref=e34]: value
              - 'link "تفاصيل العلامة التجارية: تشيزي بال" [ref=e36] [cursor=pointer]':
                - /url: /brands/CHEESYPAL
                - text: تفاصيل العلامة التجارية
          - article [ref=e37]:
            - generic [ref=e38]: storefront
            - generic [ref=e41]:
              - heading "????? ??????? ??? ?????" [level=3] [ref=e42]
              - generic [ref=e43]:
                - generic [ref=e44]: restaurant
                - generic [ref=e46]:
                  - generic [ref=e47]: info
                  - generic [ref=e48]: core
              - paragraph [ref=e49]: "????? ???????? ???? ?????? ???? ??? ??? ???? ?????."
              - 'link "تفاصيل العلامة التجارية: ????? ??????? ??? ?????" [ref=e51] [cursor=pointer]':
                - /url: /brands/DEVNOMEDIA
                - text: تفاصيل العلامة التجارية
          - article [ref=e52]:
            - generic [ref=e53]: storefront
            - generic [ref=e56]:
              - heading "????? ??????? ??? ?????" [level=3] [ref=e57]
              - generic [ref=e58]:
                - generic [ref=e59]: restaurant
                - generic [ref=e61]:
                  - generic [ref=e62]: info
                  - generic [ref=e63]: core
              - paragraph [ref=e64]: "????? ???????? ???? ?? ??? ?????? ????? ?????."
              - 'link "تفاصيل العلامة التجارية: ????? ??????? ??? ?????" [ref=e66] [cursor=pointer]':
                - /url: /brands/DEVNOMENU
                - text: تفاصيل العلامة التجارية
          - article [ref=e67]:
            - generic [ref=e68]: storefront
            - generic [ref=e71]:
              - heading "لقمة" [level=3] [ref=e72]
              - generic [ref=e73]:
                - generic [ref=e74]: restaurant
                - generic [ref=e76]:
                  - generic [ref=e77]: info
                  - generic [ref=e78]: premium
              - 'link "تفاصيل العلامة التجارية: لقمة" [ref=e80] [cursor=pointer]':
                - /url: /brands/LUQMA
                - text: تفاصيل العلامة التجارية
          - article [ref=e81]:
            - generic [ref=e82]: storefront
            - generic [ref=e85]:
              - heading "شباب" [level=3] [ref=e86]
              - generic [ref=e87]:
                - generic [ref=e88]: restaurant
                - generic [ref=e90]:
                  - generic [ref=e91]: info
                  - generic [ref=e92]: core
              - 'link "تفاصيل العلامة التجارية: شباب" [ref=e94] [cursor=pointer]':
                - /url: /brands/SHABAB
                - text: تفاصيل العلامة التجارية
          - article [ref=e95]:
            - generic [ref=e96]: storefront
            - generic [ref=e99]:
              - heading "شهالة" [level=3] [ref=e100]
              - generic [ref=e101]:
                - generic [ref=e102]: restaurant
                - generic [ref=e104]:
                  - generic [ref=e105]: info
                  - generic [ref=e106]: core
              - 'link "تفاصيل العلامة التجارية: شهالة" [ref=e108] [cursor=pointer]':
                - /url: /brands/SHHALA
                - text: تفاصيل العلامة التجارية
      - generic [ref=e109]: "????? ????? ????? ????? ????? ??????? ????????? ?????? ???????."
      - generic [ref=e114]:
        - heading "تواصل معنا" [level=2] [ref=e116]
        - link "تواصل معنا" [ref=e117] [cursor=pointer]:
          - /url: /contact
    - contentinfo [ref=e118]:
      - navigation "روابط المزيد" [ref=e119]:
        - link "عن إكال" [ref=e120] [cursor=pointer]:
          - /url: /about
        - link "الخدمات" [ref=e121] [cursor=pointer]:
          - /url: /services
        - link "الأسئلة الشائعة" [ref=e122] [cursor=pointer]:
          - /url: /faq
        - link "سياسة الخصوصية" [ref=e123] [cursor=pointer]:
          - /url: /privacy
        - link "الشروط والأحكام" [ref=e124] [cursor=pointer]:
          - /url: /terms
    - navigation "التنقل الرئيسي" [ref=e125]:
      - link "الرئيسية" [ref=e126] [cursor=pointer]:
        - /url: /
        - generic [ref=e127]: business
      - link "العلامات التجارية" [ref=e129] [cursor=pointer]:
        - /url: /brands
        - generic [ref=e130]: storefront
      - link "الوظائف" [ref=e132] [cursor=pointer]:
        - /url: /careers
        - generic [ref=e133]: work
      - link "تواصل معنا" [ref=e135] [cursor=pointer]:
        - /url: /contact
        - generic [ref=e136]: contact_page
      - button "المزيد" [ref=e138] [cursor=pointer]:
        - generic [ref=e139]: more_horiz
  - button "Open Tanstack query devtools" [ref=e191] [cursor=pointer]
  - complementary "Local API diagnostics" [ref=e240]:
    - button "API diagnostics (12)" [ref=e241] [cursor=pointer]
```

# Test source

```ts
  1   | import AxeBuilder from '@axe-core/playwright';
  2   | import { expect, test } from '@playwright/test';
  3   | 
  4   | const publicRoutes = [
  5   |   '/',
  6   |   '/about',
  7   |   '/brands',
  8   |   '/brands/SHABAB',
  9   |   '/services',
  10  |   '/contact',
  11  |   '/careers',
  12  |   '/careers/55931763-22d3-28ff-7388-f7893b99a244',
  13  |   '/privacy',
  14  |   '/terms',
  15  |   '/faq',
  16  | ] as const;
  17  | 
  18  | for (const path of publicRoutes) {
  19  |   test(`direct public route ${path} uses the standard browsing shell`, async ({ page }) => {
  20  |     await page.goto(path);
  21  |     await expect(page.locator('[data-shell="public"]')).toBeVisible();
  22  |     await expect(page.locator('.public-header')).toBeVisible();
  23  |     const heading = page.getByRole('heading', { level: 1 });
  24  |     await expect(heading).toBeVisible();
  25  |     await expect(heading).not.toHaveText(/^\s*$/u);
  26  |     await expect(page.locator('[data-shell="application"]')).toHaveCount(0);
  27  |     await page.reload();
  28  |     await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  29  |   });
  30  | }
  31  | 
  32  | test('job application uses the focused shell without public footer navigation', async ({
  33  |   page,
  34  | }) => {
  35  |   await page.goto('/careers/55931763-22d3-28ff-7388-f7893b99a244/apply');
  36  |   await expect(page.locator('.application-shell[data-shell="application"]')).toBeVisible();
  37  |   await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  38  |   await expect(page.locator('.public-header')).toHaveCount(0);
  39  |   await expect(page.locator('.public-footer')).toHaveCount(0);
  40  |   await expect(page.locator('.public-bottom-nav')).toHaveCount(0);
  41  |   await expect(page.getByRole('progressbar')).toHaveAttribute('aria-valuenow', '1');
  42  |   await page.reload();
  43  |   await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
  44  | });
  45  | 
  46  | test('detail and application back controls use safe direct-entry fallbacks', async ({ page }) => {
  47  |   await page.goto('/brands/SHABAB');
  48  |   await page.getByRole('link', { name: 'العودة إلى العلامات التجارية' }).click();
  49  |   await expect(page).toHaveURL(/\/brands$/u);
  50  | 
  51  |   await page.goto('/careers/55931763-22d3-28ff-7388-f7893b99a244');
  52  |   await page.getByRole('link', { name: 'العودة إلى الوظائف' }).click();
  53  |   await expect(page).toHaveURL(/\/careers$/u);
  54  | 
  55  |   await page.goto('/careers/55931763-22d3-28ff-7388-f7893b99a244/apply');
  56  |   await page.getByRole('link', { name: 'العودة إلى تفاصيل الوظيفة' }).click();
  57  |   await expect(page).toHaveURL(/\/careers\/55931763-22d3-28ff-7388-f7893b99a244$/u);
  58  | });
  59  | 
  60  | test('new routes start at the top and browser back restores the previous scroll position', async ({
  61  |   page,
  62  | }) => {
  63  |   await page.goto('/');
  64  |   await page.evaluate(() => {
  65  |     document.body.style.minHeight = '3000px';
  66  |     window.scrollTo(0, 900);
  67  |   });
  68  |   await expect.poll(() => page.evaluate(() => window.scrollY)).toBeGreaterThan(800);
  69  | 
  70  |   await page
  71  |     .getByRole('navigation', { name: 'التنقل الرئيسي' })
  72  |     .getByRole('link', { name: 'العلامات التجارية' })
  73  |     .click();
  74  |   await expect.poll(() => page.evaluate(() => window.scrollY)).toBeLessThan(10);
  75  | 
  76  |   await page.goBack();
  77  |   await expect(page).toHaveURL(/\/$/u);
> 78  |   await expect.poll(() => page.evaluate(() => window.scrollY)).toBeGreaterThan(800);
      |                                                                ^ Error: expect(received).toBeGreaterThan(expected)
  79  | });
  80  | 
  81  | test('public bottom navigation exposes five destinations and maps descendant routes', async ({
  82  |   page,
  83  | }) => {
  84  |   const cases = [
  85  |     ['/brands/SHABAB', 'brands'],
  86  |     ['/careers/55931763-22d3-28ff-7388-f7893b99a244', 'careers'],
  87  |     ['/privacy', 'more'],
  88  |     ['/terms', 'more'],
  89  |     ['/faq', 'more'],
  90  |   ] as const;
  91  | 
  92  |   for (const [path, destination] of cases) {
  93  |     await page.goto(path);
  94  |     const navigation = page.getByRole('navigation', { name: 'التنقل الرئيسي' });
  95  |     await expect(navigation.locator('.m3-navigation-destination')).toHaveCount(5);
  96  |     await expect(navigation.locator(`[data-destination="${destination}"]`)).toHaveAttribute(
  97  |       'aria-current',
  98  |       'page',
  99  |     );
  100 |   }
  101 | });
  102 | 
  103 | test('More opens an accessible sheet, traps Escape, and returns focus', async ({ page }) => {
  104 |   await page.goto('/');
  105 |   const moreButton = page
  106 |     .getByRole('navigation', { name: 'التنقل الرئيسي' })
  107 |     .getByRole('button', { name: 'المزيد' });
  108 | 
  109 |   await moreButton.click();
  110 |   const sheet = page.getByRole('dialog', { name: 'روابط المزيد' });
  111 |   await expect(sheet).toBeVisible();
  112 |   await expect(sheet.getByRole('link', { name: 'عن إكال' })).toBeVisible();
  113 |   await expect(moreButton).toHaveAttribute('aria-expanded', 'true');
  114 | 
  115 |   await page.keyboard.press('Escape');
  116 |   await expect(sheet).toHaveCount(0);
  117 |   await expect(moreButton).toBeFocused();
  118 | 
  119 |   await moreButton.click();
  120 |   await page
  121 |     .getByRole('dialog', { name: 'روابط المزيد' })
  122 |     .getByRole('link', { name: 'عن إكال' })
  123 |     .click();
  124 |   await expect(page.getByRole('heading', { level: 1 })).toBeFocused();
  125 | });
  126 | 
  127 | test('route navigation focuses the destination heading and clears fixed navigation', async ({
  128 |   page,
  129 | }) => {
  130 |   await page.goto('/');
  131 |   await page
  132 |     .getByRole('navigation', { name: 'التنقل الرئيسي' })
  133 |     .getByRole('link', { name: 'العلامات التجارية' })
  134 |     .click();
  135 | 
  136 |   await expect(page.getByRole('heading', { level: 1, name: 'العلامات التجارية' })).toBeFocused();
  137 | 
  138 |   const clearance = await page.evaluate(() => {
  139 |     const shell = document.querySelector<HTMLElement>('.public-shell');
  140 |     const navigation = document.querySelector<HTMLElement>('.public-bottom-nav');
  141 |     return {
  142 |       navigationHeight: navigation?.getBoundingClientRect().height ?? 0,
  143 |       paddingBottom: shell ? Number.parseFloat(getComputedStyle(shell).paddingBottom) : 0,
  144 |     };
  145 |   });
  146 |   expect(clearance.paddingBottom).toBeGreaterThanOrEqual(clearance.navigationHeight);
  147 | });
  148 | 
  149 | test('conditional Cookies and prohibited account URLs use generic unavailable behavior', async ({
  150 |   page,
  151 | }) => {
  152 |   for (const path of ['/cookies', '/login', '/register', '/applicant', '/application-status']) {
  153 |     await page.goto(path);
  154 |     await expect(page.locator('[data-unavailable="generic"]')).toBeVisible();
  155 |     await expect(page.getByRole('heading', { level: 1, name: 'الصفحة غير متاحة' })).toBeVisible();
  156 |     await expect(page.locator('form')).toHaveCount(0);
  157 |     await expect(page.locator('[data-unavailable="generic"]')).not.toContainText(
  158 |       /inactive|unpublished|closed|nonexistent|غير منشور|مغلق/u,
  159 |     );
  160 |   }
  161 | });
  162 | 
  163 | test('@a11y standard and focused shells have no automated accessibility violations', async ({
  164 |   page,
  165 | }) => {
  166 |   for (const path of ['/', '/careers/55931763-22d3-28ff-7388-f7893b99a244/apply']) {
  167 |     await page.goto(path);
  168 |     await expect(page.getByRole('heading', { level: 1 })).toBeVisible({ timeout: 15_000 });
  169 |     const results = await new AxeBuilder({ page }).analyze();
  170 |     expect(results.violations).toEqual([]);
  171 |   }
  172 | });
  173 | 
```