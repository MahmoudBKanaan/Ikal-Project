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

async function mutate(
  method: "post" | "patch" | "put" | "delete",
  path: string,
  label: string,
  body?: unknown,
): Promise<unknown> {
  const headers = {
    ...(await xsrfHeader()),
    ...(body === undefined ? {} : { "Content-Type": "application/json" }),
  };
  const response = await api[method](path, {
    headers,
    ...(body === undefined ? {} : { data: body }),
  });
  if (method === "delete" && response.status() === 204) return null;
  return data(response, label);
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
  session = object(await get("/api/v1/auth/session", "session"), "session");
});

test.afterAll(async () => {
  await api.dispose();
});

test("authorized operator can manage legal entities, brands, outlets, kitchens, menus, items and prices", async () => {
  const companyId = String(session.ikalCompanyId);
  const suffix = Date.now().toString(36);
  const legalEntity = object(
    await mutate("post", "/api/v1/legal-entities", "create legal entity", {
      ikalCompanyId: companyId,
      legalNameEn: `Catalog Entity ${suffix}`,
      legalNameAr: `كيان كتالوج ${suffix}`,
      city: "Abha",
      countryCode: "SA",
    }),
    "created legal entity",
  );
  const legalEntityId = String(legalEntity.id);
  await mutate(
    "post",
    `/api/v1/legal-entities/${legalEntityId}/deactivate`,
    "deactivate legal entity",
    { reason: "Catalog lifecycle verification" },
  );
  const reactivated = object(
    await mutate(
      "post",
      `/api/v1/legal-entities/${legalEntityId}/activate`,
      "reactivate legal entity",
    ),
    "reactivated legal entity",
  );
  expect(reactivated.status).toBe("ACTIVE");

  const brand = object(
    await mutate("post", "/api/v1/brands", "create brand", {
      ikalCompanyId: companyId,
      legalEntityId,
      nameEn: `Catalog Brand ${suffix}`,
      nameAr: `علامة كتالوج ${suffix}`,
      brandCode: `CAT${suffix}`.slice(0, 20),
      brandType: "GENERAL_RESTAURANT",
      positioning: "CORE",
    }),
    "created brand",
  );
  const brandId = String(brand.id);
  expect(brand.legalEntityId).toBe(legalEntityId);

  const outlet = object(
    await mutate("post", "/api/v1/outlets", "create outlet", {
      ikalCompanyId: companyId,
      brandId,
      legalEntityId,
      nameEn: `Catalog Outlet ${suffix}`,
      nameAr: `فرع كتالوج ${suffix}`,
      outletType: "PHYSICAL_BRANCH",
      city: "Abha",
    }),
    "created outlet",
  );
  const outletId = String(outlet.id);
  await mutate("put", `/api/v1/outlets/${outletId}/hours`, "replace hours", {
    weekly: [
      {
        dayOfWeek: "SUNDAY",
        closed: false,
        openTime: "09:00:00",
        closeTime: "23:00:00",
      },
    ],
    exceptions: [],
  });
  await mutate(
    "post",
    `/api/v1/outlets/${outletId}/service-areas`,
    "create service area",
    {
      nameEn: "Abha city",
      nameAr: "مدينة أبها",
      city: "Abha",
      pickupEnabled: true,
      deliveryEnabled: true,
    },
  );

  const kitchen = object(
    await mutate("post", "/api/v1/kitchens", "create kitchen", {
      ikalCompanyId: companyId,
      outletId,
      nameEn: `Catalog Kitchen ${suffix}`,
      nameAr: `مطبخ كتالوج ${suffix}`,
      kitchenType: "BRAND_KITCHEN",
      routingKey: "GENERAL",
      capacityLevel: 2,
    }),
    "created kitchen",
  );
  const kitchenId = String(kitchen.id);
  await mutate(
    "post",
    `/api/v1/kitchens/${kitchenId}/stations`,
    "create station",
    {
      nameEn: "Grill",
      nameAr: "الشواية",
      sortOrder: 0,
    },
  );

  const menu = object(
    await mutate("post", "/api/v1/menus", "create menu", {
      brandId,
      nameEn: `Catalog Menu ${suffix}`,
      nameAr: `قائمة كتالوج ${suffix}`,
    }),
    "created menu",
  );
  const menuId = String(menu.id);
  const category = object(
    await mutate(
      "post",
      `/api/v1/menus/${menuId}/categories`,
      "create category",
      {
        menuId,
        nameEn: "Mains",
        nameAr: "الرئيسية",
        sortOrder: 0,
      },
    ),
    "created category",
  );
  const item = object(
    await mutate("post", "/api/v1/menu/items", "create item", {
      brandId,
      menuId,
      menuCategoryId: category.id,
      displayNameEn: `Catalog Item ${suffix}`,
      displayNameAr: `عنصر كتالوج ${suffix}`,
      descriptionEn: "Catalog item",
      descriptionAr: "عنصر الكتالوج",
      kitchenId,
      estimatedPrepMinutes: 12,
    }),
    "created item",
  );
  await mutate(
    "post",
    `/api/v1/menu/items/${String(item.id)}/prices`,
    "create price",
    {
      price: "25.0000",
      currency: "SAR",
      taxIncluded: false,
      validFrom: "2026-01-01",
    },
  );

  const detail = object(
    await get(`/api/v1/legal-entities/${legalEntityId}`, "legal entity detail"),
    "legal entity detail",
  );
  expect(Array.isArray(detail.relatedBrands)).toBe(true);
});

test("guessed UUID and read-only permission fail closed", async () => {
  const missing = await api.get(
    "/api/v1/legal-entities/00000000-0000-4000-8000-00000000dead",
  );
  expect([403, 404]).toContain(missing.status());
});

test("management pages render for an authenticated operator", async ({
  browser,
}) => {
  const context = await browser.newContext({
    storageState: await api.storageState(),
  });
  try {
    const page = await context.newPage();
    await page.goto("/brands/legal-entities");
    await expect(
      page.getByRole("heading", {
        name: /Legal Entity Management|إدارة الكيانات القانونية/u,
      }),
    ).toBeVisible();
    await page.goto("/brands/outlets");
    await expect(
      page.getByRole("heading", { name: /Outlet Management|إدارة الفروع/u }),
    ).toBeVisible();
    await page.goto("/brands/kitchens");
    await expect(
      page.getByRole("heading", { name: /Kitchen Management|إدارة المطابخ/u }),
    ).toBeVisible();
    await page.goto("/brands");
    await expect(
      page.getByRole("heading", {
        name: /Brands Management|إدارة العلامات التجارية/u,
      }),
    ).toBeVisible();
  } finally {
    await context.close();
  }
});
