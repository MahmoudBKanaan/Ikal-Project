import { readFileSync } from "node:fs";
import {
  expect,
  request,
  test,
  type APIRequestContext,
} from "@playwright/test";

interface Operation {
  readonly method: string;
  readonly path: string;
  readonly operationId: string;
  readonly permissions: readonly string[];
  readonly scopePolicy: string;
  readonly block: string;
}

const backend = process.env.IKAL_BACKEND_BASE_URL ?? "http://localhost:8080";
const origin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
const yaml = readFileSync(
  new URL("../../contracts/openapi/ikal-api.yaml", import.meta.url),
  "utf8",
);
const operations = parseOperations(yaml);
const mutation = new Set(["post", "put", "patch", "delete"]);
const sensitive =
  /(?:customer|employee|payroll|salary|applicant|application|complaint|audit|security|payment|file|download|export|report|hr\/|attendance|notification|integration)/iu;
const covered = operations.filter(
  (operation) =>
    operation.path.startsWith("/api/v1/") &&
    operation.permissions.length > 0 &&
    (mutation.has(operation.method) ||
      sensitive.test(`${operation.path} ${operation.permissions.join(" ")}`)),
);
const guessed = "00000000-0000-4000-8000-00000000dead";
let anonymous: APIRequestContext;
let administrator: APIRequestContext;
let effectivePermissions = new Set<string>();

function parseOperations(source: string): Operation[] {
  const lines = source.split(/\r?\n/u);
  const result: Operation[] = [];
  let path = "";
  for (let index = 0; index < lines.length; index += 1) {
    const pathMatch = /^ {2}(\/[^:]+(?:\{[^}]+\}[^:]*)*):\s*$/u.exec(
      lines[index] ?? "",
    );
    if (pathMatch) {
      path = pathMatch[1] ?? "";
      continue;
    }
    const methodMatch = /^ {4}(get|post|put|patch|delete):\s*$/u.exec(
      lines[index] ?? "",
    );
    if (!path || !methodMatch) continue;
    const start = index;
    let end = index + 1;
    while (
      end < lines.length &&
      !/^ {4}(?:get|post|put|patch|delete):\s*$|^ {2}\/.*:\s*$/u.test(
        lines[end] ?? "",
      )
    )
      end += 1;
    const block = lines.slice(start, end).join("\n");
    const operationId =
      /^ {6}operationId:\s*([^\s]+)\s*$/mu.exec(block)?.[1] ??
      `${methodMatch[1]}-${path}`;
    const permissionBlock =
      / {6}x-required-permissions:\s*\n((?: {6}- .+\n?)*)/u.exec(block)?.[1] ??
      "";
    const permissions = [...permissionBlock.matchAll(/^ {6}- (.+)$/gmu)].map(
      (match) => match[1]?.trim() ?? "",
    );
    const scopePolicy =
      /^ {6}x-scope-policy:\s*(.+)$/mu.exec(block)?.[1]?.trim() ?? "";
    result.push({
      method: methodMatch[1] ?? "get",
      path,
      operationId,
      permissions,
      scopePolicy,
      block,
    });
    index = end - 1;
  }
  return result;
}

function probePath(path: string): string {
  return path.replace(/\{[^}]+\}/gu, guessed);
}

async function send(api: APIRequestContext, operation: Operation) {
  const options = {
    method: operation.method.toUpperCase(),
    failOnStatusCode: false,
    ...(mutation.has(operation.method)
      ? {
          data: {},
          headers: { "Idempotency-Key": `access-${operation.operationId}` },
        }
      : {}),
  };
  return api.fetch(probePath(operation.path), options);
}

test.describe.configure({ mode: "serial" });
test.beforeAll(async () => {
  anonymous = await request.newContext({
    baseURL: backend,
    extraHTTPHeaders: { Origin: origin },
  });
  administrator = await request.newContext({
    baseURL: backend,
    extraHTTPHeaders: { Origin: origin },
  });
  const password = process.env.IKAL_DEV_ADMIN_PASSWORD;
  expect(
    password,
    "Set IKAL_DEV_ADMIN_PASSWORD for generated access tests",
  ).toBeTruthy();
  const login = await administrator.post("/api/v1/auth/login", {
    data: {
      email: process.env.IKAL_DEV_ADMIN_EMAIL ?? "admin@ikal.test",
      password,
    },
  });
  expect(
    login.ok(),
    `administrator login: ${login.status()} ${await login.text()}`,
  ).toBe(true);
  const sessionResponse = await administrator.get("/api/v1/auth/session");
  expect(sessionResponse.ok()).toBe(true);
  const envelope = (await sessionResponse.json()) as {
    data?: Record<string, unknown>;
  };
  const values =
    envelope.data?.effectivePermissions ?? envelope.data?.permissions;
  expect(
    Array.isArray(values),
    "backend session must publish authoritative permissions",
  ).toBe(true);
  effectivePermissions = new Set((values as unknown[]).map(String));
});
test.afterAll(async () => {
  await anonymous.dispose();
  await administrator.dispose();
});

test("OpenAPI generated access matrix is non-empty and fully scoped", () => {
  expect(covered.length).toBeGreaterThan(100);
  for (const operation of covered) {
    expect(
      operation.permissions.length,
      `${operation.operationId} permission`,
    ).toBeGreaterThan(0);
    expect(
      operation.scopePolicy,
      `${operation.operationId} scope policy`,
    ).toMatch(/^(?:AUTHENTICATED|EXACT|GLOBAL)$/u);
    expect(
      operation.block,
      `${operation.operationId} stable access errors`,
    ).toContain("security.authentication_failed");
    expect(
      operation.block,
      `${operation.operationId} stable access errors`,
    ).toContain("security.access_denied");
  }
});

for (const operation of covered) {
  test(`${operation.operationId} denies an unauthenticated ${operation.method.toUpperCase()} probe`, async () => {
    const response = await send(anonymous, operation);
    expect(
      [401, 403, 404],
      `${operation.method.toUpperCase()} ${operation.path}: ${await response.text()}`,
    ).toContain(response.status());
  });

  test(`${operation.operationId} has a positive administrator permission grant`, () => {
    expect(
      operation.permissions.some((permission) =>
        effectivePermissions.has(permission),
      ),
      `administrator lacks every accepted permission for ${operation.operationId}: ${operation.permissions.join(", ")}`,
    ).toBe(true);
  });
}

for (const operation of covered.filter(
  (candidate) => candidate.method === "get" && candidate.path.includes("{"),
)) {
  test(`${operation.operationId} conceals a guessed direct resource identifier`, async () => {
    const response = await send(administrator, operation);
    expect(
      [403, 404],
      `${operation.method.toUpperCase()} ${operation.path}: ${await response.text()}`,
    ).toContain(response.status());
  });
}

test("replay-prone and optimistic operations publish their generated test dimensions", () => {
  const idempotent = operations.filter((operation) =>
    operation.block.includes("name: Idempotency-Key"),
  );
  const optimistic = operations.filter(
    (operation) =>
      operation.block.includes("name: If-Match") ||
      /(?:version|Version)/u.test(operation.block),
  );
  expect(
    idempotent.length,
    "idempotency-key operation inventory",
  ).toBeGreaterThan(25);
  expect(
    optimistic.length,
    "optimistic-lock operation inventory",
  ).toBeGreaterThan(0);
  for (const operation of idempotent)
    expect(
      operation.block,
      `${operation.operationId} reused-key conflict`,
    ).toContain("resource.conflict");
  for (const operation of optimistic)
    expect(
      operation.block,
      `${operation.operationId} conflict contract`,
    ).toContain("resource.conflict");
});
