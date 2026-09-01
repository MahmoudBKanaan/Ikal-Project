import {
  expect,
  request,
  test,
  type APIRequestContext,
  type APIResponse,
} from "@playwright/test";

type JsonObject = Record<string, unknown>;

const apiBaseUrl = process.env.IKAL_BACKEND_BASE_URL ?? "http://localhost:8080";
const adminEmail = process.env.IKAL_DEV_ADMIN_EMAIL ?? "admin@ikal.test";
const adminPassword = process.env.IKAL_DEV_ADMIN_PASSWORD;
const browserOrigin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";

let api: APIRequestContext;
let session: JsonObject;

function object(value: unknown, label: string): JsonObject {
  expect(value, label).not.toBeNull();
  expect(typeof value, label).toBe("object");
  expect(Array.isArray(value), label).toBe(false);
  return value as JsonObject;
}

async function data(response: APIResponse, label: string): Promise<unknown> {
  expect(
    response.ok(),
    `${label}: ${String(response.status())} ${await response.text()}`,
  ).toBe(true);
  const envelope = object(await response.json(), `${label} envelope`);
  expect(envelope.success, label).toBe(true);
  return envelope.data;
}

function content(value: unknown): unknown[] {
  if (Array.isArray(value)) return value;
  const page = object(value, "page");
  return Array.isArray(page.content) ? page.content : [];
}

async function xsrfHeader(): Promise<Record<string, string>> {
  const state = await api.storageState();
  const token = state.cookies.find(
    (cookie) => cookie.name === "XSRF-TOKEN",
  )?.value;
  expect(token, "XSRF-TOKEN cookie").toBeTruthy();
  return { "X-XSRF-TOKEN": decodeURIComponent(token ?? "") };
}

async function get(path: string, label: string): Promise<unknown> {
  return data(await api.get(path), label);
}

test.describe.configure({ mode: "serial" });

test.beforeAll(async () => {
  expect(
    adminPassword,
    "Set IKAL_DEV_ADMIN_PASSWORD for the seeded dev administrator",
  ).toBeTruthy();
  api = await request.newContext({
    baseURL: apiBaseUrl,
    extraHTTPHeaders: { Origin: browserOrigin, "Accept-Language": "en" },
  });
  await data(
    await api.post("/api/v1/auth/login", {
      data: { email: adminEmail, password: adminPassword },
    }),
    "local login",
  );
  session = object(
    await get("/api/v1/auth/session", "session bootstrap"),
    "session",
  );
});

test.afterAll(async () => {
  await api.dispose();
});

test("authentication cookie restores the server session", async () => {
  const restored = await request.newContext({
    baseURL: apiBaseUrl,
    extraHTTPHeaders: { Origin: browserOrigin, "Accept-Language": "en" },
    storageState: await api.storageState(),
  });
  try {
    const restoredSession = object(
      await data(
        await restored.get("/api/v1/auth/session"),
        "restored session",
      ),
      "restored session",
    );
    expect(restoredSession.userId).toBe(session.userId);
    expect(restoredSession.userType).toBe("INTERNAL");
  } finally {
    await restored.dispose();
  }
});

test("scope selectors use real scoped backend data and the browser can switch brand", async ({
  browser,
}) => {
  const companyId = String(session.ikalCompanyId);
  const brands = content(
    await get(`/api/v1/brands?ikalCompanyId=${companyId}`, "brands"),
  );
  expect(brands.length).toBeGreaterThan(1);
  await get(
    `/api/v1/legal-entities?ikalCompanyId=${companyId}`,
    "legal entities",
  );
  await get(`/api/v1/outlets?ikalCompanyId=${companyId}`, "outlets");
  await get(`/api/v1/kitchens?ikalCompanyId=${companyId}`, "kitchens");

  const context = await browser.newContext({
    storageState: await api.storageState(),
  });
  try {
    const page = await context.newPage();
    await page.goto("/scope/brands");
    await expect(
      page.getByRole("heading", { name: /Brand selector|اختيار العلامة/u }),
    ).toBeVisible();
    const choices = page.locator(".brand-card:not([disabled])");
    await expect(choices.first()).toBeVisible();
    const selectedName = (
      await choices.first().locator("strong").textContent()
    )?.trim();
    await choices.first().click();
    await expect(page).toHaveURL(/\/dashboard$/u);
    if (selectedName)
      await expect(
        page.getByText(selectedName, { exact: false }).first(),
      ).toBeVisible();
  } finally {
    await context.close();
  }
});

test("cross-brand switch evicts the previous scope from browser-visible state", async ({
  browser,
}) => {
  const context = await browser.newContext({
    storageState: await api.storageState(),
  });
  try {
    const page = await context.newPage();
    await page.goto("/scope/brands");
    const firstChoice = page
      .locator('button.brand-card[aria-pressed="false"]:not([disabled])')
      .first();
    await expect(firstChoice).toBeVisible();
    await firstChoice.click();
    await expect(page).toHaveURL(/\/dashboard$/u);

    const firstPersisted = await page.evaluate(() =>
      sessionStorage.getItem("ikal-ifm.session.scope-ids.v1"),
    );
    expect(firstPersisted).not.toBeNull();
    const firstScope = JSON.parse(firstPersisted ?? "{}") as {
      readonly brandId?: unknown;
    };
    expect(typeof firstScope.brandId).toBe("string");

    await page.goto("/scope/brands");
    const secondChoice = page
      .locator('button.brand-card[aria-pressed="false"]:not([disabled])')
      .first();
    await expect(secondChoice).toBeVisible();
    await expect(secondChoice).toBeEnabled();
    await secondChoice.click();
    await expect(page).toHaveURL(/\/dashboard$/u);

    const persisted = await page.evaluate(() =>
      sessionStorage.getItem("ikal-ifm.session.scope-ids.v1"),
    );
    expect(persisted).not.toBeNull();
    const secondScope = JSON.parse(persisted ?? "{}") as {
      readonly brandId?: unknown;
    };
    expect(typeof secondScope.brandId).toBe("string");
    expect(secondScope.brandId).not.toBe(firstScope.brandId);
    expect(persisted).not.toContain(String(firstScope.brandId));
  } finally {
    await context.close();
  }
});

test("menus, items, and prices load from the real backend", async () => {
  const companyId = String(session.ikalCompanyId);
  const brands = content(
    await get(`/api/v1/brands?ikalCompanyId=${companyId}`, "brands for menu"),
  );
  let selected: { brandId: string; menu: JsonObject } | null = null;
  for (const candidate of brands) {
    const brandId = String(object(candidate, "brand").id);
    const menus = content(
      await get(`/api/v1/menus?brandId=${brandId}`, `menus for ${brandId}`),
    );
    if (menus.length > 0) {
      selected = { brandId, menu: object(menus[0], "menu") };
      break;
    }
  }
  expect(selected, "at least one seeded brand must have a menu").not.toBeNull();
  if (selected === null) throw new Error("Seeded brand menu is required");
  const menuId = String(selected.menu.id);
  await get(`/api/v1/menus/${menuId}`, "menu detail");
  const items = content(
    await get(
      `/api/v1/menu/items?brandId=${selected.brandId}&menuId=${menuId}`,
      "menu items",
    ),
  );
  expect(items.length).toBeGreaterThan(0);
  const itemId = String(object(items[0], "item").id);
  await get(`/api/v1/menu/items/${itemId}`, "item detail");
  await get(`/api/v1/menu/items/${itemId}/prices`, "item prices");
});

for (const check of [
  ["orders", "/api/v1/orders?page=0&size=20"],
  ["complaints", "/api/v1/complaints?page=0&size=20"],
  ["users", "/api/v1/security/users"],
  ["employees", "/api/v1/hr/employees"],
  ["content", "/api/v1/content/pages"],
  ["audit", "/api/v1/audit/events?limit=100&offset=0"],
  ["security log", "/api/v1/audit/security-events?limit=100&offset=0"],
] as const) {
  test(`${check[0]} retained contract returns real backend data`, async () => {
    const result = await get(check[1], check[0]);
    expect(content(result).length, `${check[0]} seeded rows`).toBeGreaterThan(
      0,
    );
  });
}

test("IFM content mutation is visible through the anonymous public projection and after refresh", async () => {
  const pages = content(await get("/api/v1/content/pages", "content pages"));
  const existing = pages.find(
    (value) => object(value, "content page").slug === "ifm-e2e-projection",
  );
  const marker = `IFM projection ${String(Date.now())}`;
  const body = {
    slug: "ifm-e2e-projection",
    titleEn: marker,
    titleAr: "اختبار تكامل واجهة الإدارة",
    pageType: "HOME",
  };
  const headers = await xsrfHeader();
  const managed = existing
    ? await data(
        await api.patch(
          `/api/v1/content/pages/${String(object(existing, "page").id)}`,
          {
            data: body,
            headers,
          },
        ),
        "update content page",
      )
    : await data(
        await api.post("/api/v1/content/pages", { data: body, headers }),
        "create content page",
      );
  const pageId = String(object(managed, "managed page").id);
  await data(
    await api.post(`/api/v1/content/pages/${pageId}/publish`, {
      headers: {
        ...headers,
        "Idempotency-Key": `ifm-content-publish-${String(Date.now())}`,
      },
    }),
    "publish content page",
  );

  const publicPage = object(
    await data(
      await api.get("/api/v1/public/pages/ifm-e2e-projection", {
        headers: { "Accept-Language": "en" },
      }),
      "public content projection",
    ),
    "public page",
  );
  expect(JSON.stringify(publicPage)).toContain(marker);

  const refreshed = content(
    await get("/api/v1/content/pages", "content pages after refresh"),
  );
  expect(
    refreshed.some(
      (value) => object(value, "refreshed page").titleEn === marker,
    ),
  ).toBe(true);
});
