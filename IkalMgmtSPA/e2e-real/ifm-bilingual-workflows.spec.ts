import {
  expect,
  request,
  test,
  type APIRequestContext,
} from "@playwright/test";
import { mkdirSync, writeFileSync } from "node:fs";

type Locale = "ar" | "en";
type JsonObject = Record<string, unknown>;

const backend = process.env.IKAL_BACKEND_BASE_URL ?? "http://localhost:8080";
const origin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
const password = process.env.IKAL_DEV_ADMIN_PASSWORD;
let api: APIRequestContext;
let storageState: Awaited<ReturnType<APIRequestContext["storageState"]>>;

const screenPaths: Readonly<Record<string, string>> = {
  "IFM-01": "/auth/login",
  "IFM-02": "/auth/password-reset",
  "IFM-03": "/settings/security/authentication",
  "IFM-04": "/dashboard",
  "IFM-05": "/scope/brands",
  "IFM-06": "/scope/legal-entities",
  "IFM-07": "/scope/outlets",
  "IFM-08": "/menus",
  "IFM-09": "/menu/items/new",
  "IFM-10": "/menu/items/:itemId/prices",
  "IFM-11": "/menu/modifiers",
  "IFM-12": "/marketing/offers",
  "IFM-13": "/marketing/loyalty",
  "IFM-14": "/customers",
  "IFM-15": "/customers/:customerId",
  "IFM-16": "/customers/blacklist",
  "IFM-17": "/orders",
  "IFM-18": "/orders/:orderId",
  "IFM-19": "/delivery",
  "IFM-20": "/complaints",
  "IFM-21": "/content/ikal",
  "IFM-22": "/brands",
  "IFM-23": "/inventory",
  "IFM-24": "/security/users",
  "IFM-25": "/security/roles",
  "IFM-26": "/security/scopes",
  "IFM-27": "/recruitment/jobs",
  "IFM-28": "/recruitment/applications",
  "IFM-29": "/recruitment/applications/:applicationId",
  "IFM-30": "/hr/employees",
  "IFM-31": "/hr/employees/:employeeId",
  "IFM-32": "/hr/employees/:employeeId/edit",
  "IFM-33": "/payroll",
  "IFM-34": "/hr/onboarding",
  "IFM-35": "/hr/terminations",
  "IFM-36": "/hr/requests",
  "IFM-37": "/audit/events",
  "IFM-38": "/audit/security-events",
  "IFM-39": "/reports",
  "IFM-40": "/settings",
  "IFM-41": "/purchasing",
  "IFM-42": "/inventory/waste",
  "IFM-43": "/hr/attendance",
  "IFM-44": "/finance/accounting",
  "IFM-45": "/finance/tax",
  "IFM-46": "/notifications",
  "IFM-47": "/integrations",
  "IFM-48": "/platform-orders",
};

function object(value: unknown): JsonObject {
  expect(value).not.toBeNull();
  expect(typeof value).toBe("object");
  expect(Array.isArray(value)).toBe(false);
  return value as JsonObject;
}

function rows(value: unknown): JsonObject[] {
  const data = object(value).data;
  if (Array.isArray(data)) return data as JsonObject[];
  const page = object(data);
  const candidates = [page.content, page.items, page.results];
  const list = candidates.find(Array.isArray) ?? [];
  return list as JsonObject[];
}

async function firstId(path: string, label: string): Promise<string> {
  const response = await api.get(path);
  expect(
    response.ok(),
    `${label}: ${response.status()} ${await response.text()}`,
  ).toBe(true);
  const list = rows(await response.json());
  expect(list.length, `${label} requires a seeded row`).toBeGreaterThan(0);
  return String(list[0]?.id);
}

async function firstMenuItemId(): Promise<string> {
  const sessionResponse = await api.get("/api/v1/auth/session");
  expect(sessionResponse.ok(), "authoritative session for menu lookup").toBe(
    true,
  );
  const session = object(object(await sessionResponse.json()).data);
  const companyId = String(session.ikalCompanyId);
  const brandResponse = await api.get(
    `/api/v1/brands?ikalCompanyId=${encodeURIComponent(companyId)}`,
  );
  expect(brandResponse.ok(), "brands for menu-item lookup").toBe(true);

  for (const brand of rows(await brandResponse.json())) {
    const brandId = String(brand.id);
    const menuResponse = await api.get(
      `/api/v1/menus?brandId=${encodeURIComponent(brandId)}`,
    );
    if (!menuResponse.ok()) continue;
    for (const menu of rows(await menuResponse.json())) {
      const menuId = String(menu.id);
      const itemResponse = await api.get(
        `/api/v1/menu/items?brandId=${encodeURIComponent(brandId)}&menuId=${encodeURIComponent(menuId)}`,
      );
      if (!itemResponse.ok()) continue;
      const items = rows(await itemResponse.json());
      const itemId = items[0]?.id;
      if (typeof itemId === "string") return itemId;
    }
  }

  throw new Error("menu item requires a seeded row");
}

async function resolvedPath(screenId: string): Promise<string> {
  const configured = screenPaths[screenId];
  expect(configured, `${screenId} route`).toBeTruthy();
  let path = configured ?? "";
  if (path.includes(":customerId"))
    path = path.replace(
      ":customerId",
      await firstId("/api/v1/customers?page=0&size=1", "customer"),
    );
  if (path.includes(":orderId"))
    path = path.replace(
      ":orderId",
      await firstId("/api/v1/orders?page=0&size=1", "order"),
    );
  if (path.includes(":applicationId"))
    path = path.replace(
      ":applicationId",
      await firstId(
        "/api/v1/recruitment/applications?page=0&size=1",
        "application",
      ),
    );
  if (path.includes(":employeeId"))
    path = path.replace(
      ":employeeId",
      await firstId("/api/v1/hr/employees?page=0&size=1", "employee"),
    );
  if (path.includes(":itemId"))
    path = path.replace(":itemId", await firstMenuItemId());
  return path;
}

test.describe.configure({ mode: "serial" });
test.beforeAll(async () => {
  expect(
    password,
    "Set IKAL_DEV_ADMIN_PASSWORD for integrated E2E",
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
    `local backend login: ${login.status()} ${await login.text()}`,
  ).toBe(true);
  storageState = await api.storageState();
  const seedManifest = await api.get("/api/v1/dev/seed-manifest");
  expect(
    seedManifest.ok(),
    `seed manifest: ${seedManifest.status()} ${await seedManifest.text()}`,
  ).toBe(true);
  mkdirSync("reports", { recursive: true });
  const seedEnvelope = object(await seedManifest.json());
  const seedData = object(seedEnvelope.data);
  const stableSeedData = { ...seedData };
  delete stableSeedData.generatedAt;
  writeFileSync(
    "reports/ifm-real-backend-seed-manifest.json",
    `${JSON.stringify({ schemaVersion: 1, data: stableSeedData }, null, 2)}\n`,
    "utf8",
  );
});
test.afterAll(async () => api.dispose());

for (const [screenId, rawPath] of Object.entries(screenPaths)) {
  for (const locale of ["ar", "en"] as const satisfies readonly Locale[]) {
    test(`${screenId} has a ${locale} workflow against the real backend`, async ({
      browser,
    }) => {
      const anonymous = screenId === "IFM-01" || screenId === "IFM-02";
      const context = await browser.newContext(
        anonymous
          ? {}
          : { storageState, locale: locale === "ar" ? "ar-SA" : "en-US" },
      );
      await context.addInitScript(
        ({ key, value }) => {
          localStorage.setItem(key, value);
        },
        {
          key: "ikal-ifm.preference.locale",
          value: locale,
        },
      );
      try {
        const page = await context.newPage();
        const apiResponses: number[] = [];
        page.on("response", (response) => {
          if (response.url().includes("/api/v1/"))
            apiResponses.push(response.status());
        });
        await page.goto(
          rawPath.includes(":") ? await resolvedPath(screenId) : rawPath,
        );
        await expect(page.locator("html")).toHaveAttribute("lang", locale);
        await expect(page.locator("html")).toHaveAttribute(
          "dir",
          locale === "ar" ? "rtl" : "ltr",
        );
        await expect(page.locator("main").first()).toBeVisible();
        await expect(page.locator("h1").first()).toBeVisible();
        expect(
          apiResponses.some((status) => status >= 500),
          "no backend 5xx response",
        ).toBe(false);
        if (!anonymous)
          expect(
            apiResponses.length,
            `${screenId} must call the real API`,
          ).toBeGreaterThan(0);
      } finally {
        await context.close();
      }
    });
  }
}
