import { mkdirSync, writeFileSync } from "node:fs";
import {
  expect,
  request,
  test,
  type APIRequestContext,
} from "@playwright/test";

interface Measurement {
  readonly name: string;
  readonly path: string;
  readonly durationMs: number;
  readonly status: number;
  readonly responseBytes: number;
}

const backend = process.env.IKAL_BACKEND_BASE_URL ?? "http://localhost:8080";
const origin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
const maximumReadMs = Number(process.env.IKAL_E2E_READ_SMOKE_MS ?? 2_500);
const maximumWriteMs = Number(process.env.IKAL_E2E_WRITE_SMOKE_MS ?? 3_500);
const measurements: Measurement[] = [];
let api: APIRequestContext;
let authenticatedState: Awaited<ReturnType<APIRequestContext["storageState"]>>;

async function measure(
  name: string,
  path: string,
  maximumMs: number,
  options?: Parameters<APIRequestContext["fetch"]>[1],
) {
  const started = performance.now();
  const response = await api.fetch(path, {
    failOnStatusCode: false,
    ...options,
  });
  const body = await response.body();
  const durationMs = Math.round((performance.now() - started) * 100) / 100;
  measurements.push({
    name,
    path,
    durationMs,
    status: response.status(),
    responseBytes: body.length,
  });
  expect(
    response.ok(),
    `${name}: ${response.status()} ${body.toString("utf8")}`,
  ).toBe(true);
  expect(durationMs, `${name} local smoke threshold`).toBeLessThanOrEqual(
    maximumMs,
  );
  expect(body.length, `${name} bounded response`).toBeLessThan(2_000_000);
  return JSON.parse(body.toString("utf8")) as { data?: unknown };
}

test.describe.configure({ mode: "serial" });
test.beforeAll(async () => {
  const password = process.env.IKAL_DEV_ADMIN_PASSWORD;
  expect(
    password,
    "Set IKAL_DEV_ADMIN_PASSWORD for performance smoke",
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
  expect(login.ok()).toBe(true);
  authenticatedState = await api.storageState();
});
test.afterAll(async () => {
  mkdirSync("reports", { recursive: true });
  writeFileSync(
    "reports/ifm-real-backend-performance.json",
    `${JSON.stringify(
      {
        schemaVersion: 1,
        suite: "real-backend-performance-smoke",
        generatedAt: new Date().toISOString(),
        thresholds: {
          maximumReadMs,
          maximumWriteMs,
          maximumResponseBytes: 2_000_000,
        },
        measurements,
      },
      null,
      2,
    )}\n`,
    "utf8",
  );
  await api.dispose();
});

test("dashboard, paged lists, and searches stay bounded", async () => {
  await measure("dashboard", "/api/v1/dashboard", maximumReadMs);
  for (const [name, path] of [
    ["customers page", "/api/v1/customers?page=0&size=20"],
    ["customers search", "/api/v1/customers?page=0&size=20&query=test"],
    ["orders page", "/api/v1/orders?page=0&size=20"],
    ["employees page", "/api/v1/hr/employees?page=0&size=20"],
    ["audit page", "/api/v1/audit/events?limit=20&offset=0"],
    ["inventory items", "/api/v1/inventory/items?page=0&size=20"],
  ] as const)
    await measure(name, path, maximumReadMs);
});

test("oversized pages are rejected instead of producing an unbounded query", async () => {
  for (const path of [
    "/api/v1/customers?page=0&size=100000",
    "/api/v1/orders?page=0&size=100000",
    "/api/v1/hr/employees?page=0&size=100000",
    "/api/v1/audit/events?limit=100000&offset=0",
  ]) {
    const response = await api.get(path, { failOnStatusCode: false });
    expect(
      [400, 422],
      `${path}: ${response.status()} ${await response.text()}`,
    ).toContain(response.status());
  }
});

test("representative write is bounded and idempotent", async () => {
  const token = (await api.storageState()).cookies.find(
    (cookie) => cookie.name === "XSRF-TOKEN",
  )?.value;
  const key = `performance-${crypto.randomUUID()}`;
  const options = {
    method: "POST",
    headers: {
      "X-XSRF-TOKEN": decodeURIComponent(token ?? ""),
      "Idempotency-Key": key,
    },
    data: {
      originalFilename: "performance-smoke.txt",
      contentType: "text/plain",
      sizeBytes: 16,
      purpose: "OTHER",
    },
  };
  const first = await measure(
    "upload ticket write",
    "/api/v1/files/upload-requests",
    maximumWriteMs,
    options,
  );
  const replay = await measure(
    "upload ticket replay",
    "/api/v1/files/upload-requests",
    maximumWriteMs,
    options,
  );
  expect(replay.data).toEqual(first.data);
});

test("bounded report export creation stays within the write threshold", async () => {
  const definitions = await measure(
    "report definitions",
    "/api/v1/reports/definitions",
    maximumReadMs,
  );
  const definitionPayload = definitions.data;
  const rows = Array.isArray(definitionPayload)
    ? (definitionPayload as Record<string, unknown>[])
    : definitionPayload !== null &&
        typeof definitionPayload === "object" &&
        Array.isArray((definitionPayload as { content?: unknown }).content)
      ? (definitionPayload as { content: Record<string, unknown>[] }).content
      : [];
  expect(rows.length, "seeded report definition").toBeGreaterThan(0);
  const definition = rows[0];
  expect(definition).toBeDefined();
  if (definition === undefined)
    throw new Error("Report definition is required");
  const token = (await api.storageState()).cookies.find(
    (cookie) => cookie.name === "XSRF-TOKEN",
  )?.value;
  await measure(
    "bounded report export",
    `/api/v1/reports/${encodeURIComponent(String(definition.code))}/exports`,
    maximumWriteMs,
    {
      method: "POST",
      headers: {
        "X-XSRF-TOKEN": decodeURIComponent(token ?? ""),
        "Idempotency-Key": `report-performance-${crypto.randomUUID()}`,
      },
      data: { limit: Math.min(Number(definition.maximumExportRows ?? 20), 20) },
    },
  );
});

test("SPA list rendering does not fan out into row-by-row API calls", async ({
  browser,
}) => {
  const context = await browser.newContext({
    storageState: authenticatedState,
  });
  try {
    const page = await context.newPage();
    for (const path of [
      "/dashboard",
      "/customers",
      "/orders",
      "/hr/employees",
    ]) {
      let calls = 0;
      const count = (response: { url(): string }) => {
        if (response.url().includes("/api/v1/")) calls += 1;
      };
      page.on("response", count);
      await page.goto(path);
      await expect(page.locator("main").first()).toBeVisible();
      await page.waitForLoadState("networkidle");
      page.off("response", count);
      expect(calls, `${path} API request budget`).toBeLessThanOrEqual(12);
    }
  } finally {
    await context.close();
  }
});
