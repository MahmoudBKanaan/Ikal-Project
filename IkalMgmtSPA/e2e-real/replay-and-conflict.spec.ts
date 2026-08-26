import {
  expect,
  request,
  test,
  type APIRequestContext,
  type APIResponse,
} from "@playwright/test";

type JsonObject = Record<string, unknown>;
const backend = process.env.IKAL_BACKEND_BASE_URL ?? "http://localhost:8080";
const origin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
let api: APIRequestContext;

function object(value: unknown, label: string): JsonObject {
  expect(value, label).not.toBeNull();
  expect(typeof value, label).toBe("object");
  expect(Array.isArray(value), label).toBe(false);
  return value as JsonObject;
}

async function envelope(
  response: APIResponse,
  label: string,
): Promise<JsonObject> {
  expect(
    response.ok(),
    `${label}: ${response.status()} ${await response.text()}`,
  ).toBe(true);
  const body = object(await response.json(), `${label} envelope`);
  expect(body.success, label).toBe(true);
  return object(body.data, `${label} data`);
}

async function headers(key?: string): Promise<Record<string, string>> {
  const token = (await api.storageState()).cookies.find(
    (cookie) => cookie.name === "XSRF-TOKEN",
  )?.value;
  expect(token, "XSRF-TOKEN").toBeTruthy();
  return {
    "X-XSRF-TOKEN": decodeURIComponent(token ?? ""),
    ...(key ? { "Idempotency-Key": key } : {}),
  };
}

test.describe.configure({ mode: "serial" });
test.beforeAll(async () => {
  const password = process.env.IKAL_DEV_ADMIN_PASSWORD;
  expect(password, "Set IKAL_DEV_ADMIN_PASSWORD for replay tests").toBeTruthy();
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
});
test.afterAll(async () => api.dispose());

test("double-click, retry after a lost response, and key reuse create one upload ticket", async () => {
  const key = `ifm-upload-${crypto.randomUUID()}`;
  const body = {
    originalFilename: "إثبات-evidence.txt",
    contentType: "text/plain",
    sizeBytes: 12,
    purpose: "OTHER",
  };
  const options = {
    data: body,
    headers: await headers(key),
    failOnStatusCode: false,
  };
  const [first, doubleClick] = await Promise.all([
    api.post("/api/v1/files/upload-requests", options),
    api.post("/api/v1/files/upload-requests", options),
  ]);
  const firstData = await envelope(first, "first upload ticket");
  const doubleClickData = await envelope(
    doubleClick,
    "double-click upload ticket",
  );
  expect(doubleClickData.uploadRequestId).toBe(firstData.uploadRequestId);

  // Discarding the first response models a committed write whose response was lost.
  const retry = await api.post("/api/v1/files/upload-requests", options);
  expect((await envelope(retry, "lost-response retry")).uploadRequestId).toBe(
    firstData.uploadRequestId,
  );

  const mismatched = await api.post("/api/v1/files/upload-requests", {
    data: { ...body, originalFilename: "different.txt" },
    headers: await headers(key),
    failOnStatusCode: false,
  });
  expect(mismatched.status()).toBe(409);
  const failure = object(await mismatched.json(), "reused-key failure");
  expect(object(failure.error, "reused-key error").code).toBe(
    "resource.conflict",
  );
});

test("stale menu update returns the shared optimistic conflict contract", async () => {
  const session = await envelope(
    await api.get("/api/v1/auth/session"),
    "session",
  );
  const brandsEnvelope = object(
    await (
      await api.get(
        `/api/v1/brands?ikalCompanyId=${String(session.ikalCompanyId)}`,
      )
    ).json(),
    "brands",
  );
  const brandsData = brandsEnvelope.data;
  const brands = Array.isArray(brandsData)
    ? brandsData
    : (object(brandsData, "brand page").content as unknown[]);
  expect(brands.length, "seeded brand").toBeGreaterThan(0);
  const brandId = String(object(brands[0], "brand").id);
  const suffix = Date.now().toString(36);
  const created = await envelope(
    await api.post("/api/v1/menus", {
      headers: await headers(),
      data: {
        brandId,
        nameEn: `Conflict ${suffix}`,
        nameAr: `تعارض ${suffix}`,
      },
    }),
    "create conflict menu",
  );
  const id = String(created.id);
  const version = Number(created.version);
  expect(Number.isInteger(version)).toBe(true);
  const staleDraft = {
    nameEn: `First ${suffix}`,
    nameAr: `الأول ${suffix}`,
    version,
  };
  await envelope(
    await api.patch(`/api/v1/menus/${id}`, {
      headers: await headers(),
      data: staleDraft,
    }),
    "first update",
  );
  const stale = await api.patch(`/api/v1/menus/${id}`, {
    headers: await headers(),
    data: { ...staleDraft, nameEn: `Preserved draft ${suffix}` },
    failOnStatusCode: false,
  });
  expect(stale.status()).toBe(409);
  const failure = object(await stale.json(), "stale update envelope");
  expect(object(failure.error, "stale update error").code).toBe(
    "resource.conflict",
  );
});
