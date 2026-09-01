import AxeBuilder from "@axe-core/playwright";
import {
  expect,
  request,
  test,
  type APIRequestContext,
  type Browser,
  type BrowserContext,
  type Page,
} from "@playwright/test";

const backend = process.env.IKAL_BACKEND_BASE_URL ?? "http://localhost:8080";
const origin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
const qualityRoutes = [
  "/dashboard",
  "/menus",
  "/customers",
  "/orders",
  "/complaints",
  "/content",
  "/inventory",
  "/recruitment/jobs",
  "/hr/employees",
  "/payroll",
  "/audit/events",
  "/reports",
  "/settings",
  "/purchasing",
  "/inventory/waste",
  "/hr/attendance",
  "/finance/accounting",
  "/finance/tax",
  "/notifications",
  "/integrations",
  "/platform-orders",
] as const;
let api: APIRequestContext;
let authenticatedState: Awaited<ReturnType<APIRequestContext["storageState"]>>;

async function authenticatedContext(
  browser: Browser,
  locale: "ar" | "en" = "en",
): Promise<BrowserContext> {
  const context = await browser.newContext({
    storageState: authenticatedState,
    locale: locale === "ar" ? "ar-SA" : "en-US",
  });
  await context.addInitScript(
    ({ key, value }) => {
      localStorage.setItem(key, value);
    },
    {
      key: "ikal-ifm.preference.locale",
      value: locale,
    },
  );
  return context;
}

async function gotoSettled(page: Page, path: string) {
  await page.goto(path);
  const main = page.locator("main").first();
  await expect(main).toBeVisible();
  await expect(main.locator("h1:not(.visually-hidden)").first()).toBeVisible();
  await expect(main.locator('[aria-busy="true"]')).toHaveCount(0);
}

test.describe.configure({ mode: "serial" });
test.beforeAll(async () => {
  const password = process.env.IKAL_DEV_ADMIN_PASSWORD;
  expect(
    password,
    "Set IKAL_DEV_ADMIN_PASSWORD for integrated quality QA",
  ).toBeTruthy();
  api = await request.newContext({
    baseURL: backend,
    extraHTTPHeaders: { Origin: origin },
  });
  const login = await api.post("/api/v1/auth/login", {
    data: {
      email: process.env.IKAL_DEV_ADMIN_EMAIL ?? "admin@ikal.test",
      password,
    },
  });
  expect(
    login.ok(),
    `administrator login: ${login.status()} ${await login.text()}`,
  ).toBe(true);
  authenticatedState = await api.storageState();
});
test.afterAll(async () => api.dispose());

for (const locale of ["ar", "en"] as const) {
  test(`${locale} feature surfaces pass axe and expose screen-reader landmarks`, async ({
    browser,
  }) => {
    const context = await authenticatedContext(browser, locale);
    try {
      const page = await context.newPage();
      for (const path of qualityRoutes) {
        await test.step(path, async () => {
          await gotoSettled(page, path);
          await expect(page.locator("html")).toHaveAttribute(
            "dir",
            locale === "ar" ? "rtl" : "ltr",
          );
          await expect(page.locator("main")).toHaveCount(1);
          await expect(page.locator("h1")).toHaveCount(1);
          const snapshot = await page.locator("main").ariaSnapshot();
          expect(snapshot, `${path} accessible main tree`).toMatch(/heading/u);
          const results = await new AxeBuilder({ page })
            .include("main")
            .analyze();
          expect(results.violations, `${path} axe violations`).toEqual([]);
        });
      }
    } finally {
      await context.close();
    }
  });
}

test("keyboard focus, 200 percent zoom, and reduced motion remain usable", async ({
  browser,
}) => {
  const context = await authenticatedContext(browser);
  const page = await context.newPage();
  try {
    await page.emulateMedia({ reducedMotion: "reduce" });
    await page.setViewportSize({ width: 640, height: 720 });
    await gotoSettled(page, "/dashboard");
    await page.keyboard.press("Tab");
    await expect(
      page.getByRole("link", { name: /Skip to content|تخطَّ إلى المحتوى/u }),
    ).toBeFocused();
    await page.keyboard.press("Enter");
    await expect(page.locator("main")).toBeFocused();
    const layout = await page.evaluate<{
      clientWidth: number;
      scrollWidth: number;
      animated: boolean;
    }>(`({
      clientWidth: document.documentElement.clientWidth,
      scrollWidth: document.documentElement.scrollWidth,
      animated: [...document.querySelectorAll("*")].some((element) => {
        const style = getComputedStyle(element);
        const seconds = (value) => Math.max(...value.split(",").map((part) => {
          const duration = Number.parseFloat(part);
          return part.trim().endsWith("ms") ? duration / 1000 : duration;
        }));
        return seconds(style.animationDuration) > 0.001 ||
          seconds(style.transitionDuration) > 0.001;
      })
    })`);
    expect(layout.scrollWidth).toBeLessThanOrEqual(layout.clientWidth);
    expect(layout.animated).toBe(false);
  } finally {
    await context.close();
  }
});

test("private browser surfaces do not retain tokens, PII, filenames, or signed URLs", async ({
  browser,
}) => {
  const context = await authenticatedContext(browser);
  const consoleMessages: string[] = [];
  const page = await context.newPage();
  page.on("console", (message) => consoleMessages.push(message.text()));
  try {
    for (const path of [
      "/customers",
      "/complaints",
      "/recruitment/applications",
      "/hr/employees",
      "/payroll",
      "/audit/events",
    ]) {
      await gotoSettled(page, path);
    }
    const retained = await page.evaluate<{
      storage: unknown[];
      cacheEntries: string[];
      currentUrl: string;
      resources: string[];
    }>(`(async () => {
      const storage = [...Object.entries(localStorage), ...Object.entries(sessionStorage)];
      const cacheEntries = [];
      for (const name of await caches.keys()) {
        const cache = await caches.open(name);
        for (const cachedRequest of await cache.keys()) {
          cacheEntries.push(cachedRequest.url);
          const response = await cache.match(cachedRequest);
          if (response !== undefined) cacheEntries.push((await response.clone().text()).slice(0, 50000));
        }
      }
      return {
        storage,
        cacheEntries,
        currentUrl: location.href,
        resources: performance.getEntriesByType("resource").map((entry) => entry.name)
      };
    })()`);
    const serialized = JSON.stringify({ retained, consoleMessages });
    expect(serialized).not.toMatch(
      /eyJ[a-zA-Z0-9_-]{10,}\.[a-zA-Z0-9_-]{10,}\.[a-zA-Z0-9_-]{5,}/u,
    );
    expect(serialized).not.toMatch(
      /(?:access_token|refresh_token|id_token|client_secret|password)=/iu,
    );
    expect(serialized).not.toMatch(
      /(?:X-Amz-Signature|X-Amz-Credential|signedUrl|downloadUrl)=/iu,
    );
    expect(serialized).not.toMatch(
      /(?:passport|iqama|national.?id|cvData|complaintText|originalFilename)["'=:\s]+[^,}\]]{4,}/iu,
    );
    for (const resource of retained.resources.filter((value) =>
      /analytics|telemetry|collect|beacon/iu.test(value),
    )) {
      expect(resource).not.toMatch(
        /(?:email|phone|name|file|complaint|token|signature)=/iu,
      );
    }
  } finally {
    await context.close();
  }
});

test("offline and revoked-session recovery clear or protect private state", async ({
  browser,
}) => {
  const context = await authenticatedContext(browser);
  const page = await context.newPage();
  try {
    await gotoSettled(page, "/customers");
    await page.getByRole("button", { name: /Filters|عوامل التصفية/u }).click();
    await expect(page.getByRole("searchbox")).toBeVisible();
    await context.setOffline(true);
    await page.getByRole("searchbox").fill(`offline-${String(Date.now())}`);
    await expect(
      page.getByText(/You are offline|أنت غير متصل بالإنترنت/u).first(),
    ).toBeVisible();
    await context.setOffline(false);
    await page.reload();
    await expect(page.locator("main").first()).toBeVisible();

    const xsrf = authenticatedState.cookies.find(
      (cookie) => cookie.name === "XSRF-TOKEN",
    )?.value;
    const logout = await context.request.post(
      `${backend}/api/v1/auth/session/logout`,
      {
        headers: {
          Origin: origin,
          "X-XSRF-TOKEN": decodeURIComponent(xsrf ?? ""),
        },
      },
    );
    expect(logout.ok(), `session logout: ${await logout.text()}`).toBe(true);
    await page.goto("/customers");
    await expect(page).toHaveURL(/\/auth\/(?:login|session-revoked)/u);
    const privateState = await page.evaluate<{
      local: string[];
      session: string[];
    }>(`({
      local: Object.keys(localStorage).filter((key) => key.startsWith("ikal-ifm.session")),
      session: Object.keys(sessionStorage).filter((key) => key.startsWith("ikal-ifm.session"))
    })`);
    expect(privateState).toEqual({ local: [], session: [] });
  } finally {
    await context.close();
  }
});
