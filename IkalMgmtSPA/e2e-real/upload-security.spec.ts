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

async function data(response: APIResponse, label: string): Promise<JsonObject> {
  expect(
    response.ok(),
    `${label}: ${response.status()} ${await response.text()}`,
  ).toBe(true);
  return object(
    object(await response.json(), `${label} envelope`).data,
    `${label} data`,
  );
}

async function mutationHeaders(key = crypto.randomUUID()) {
  const token = (await api.storageState()).cookies.find(
    (cookie) => cookie.name === "XSRF-TOKEN",
  )?.value;
  return {
    "X-XSRF-TOKEN": decodeURIComponent(token ?? ""),
    "Idempotency-Key": key,
  };
}

async function ticket(
  originalFilename: string,
  contentType: string,
  content: Buffer,
) {
  const created = await data(
    await api.post("/api/v1/files/upload-requests", {
      headers: await mutationHeaders(),
      data: {
        originalFilename,
        contentType,
        sizeBytes: content.length,
        purpose: "OTHER",
      },
    }),
    `ticket ${originalFilename}`,
  );
  return { created, content };
}

async function upload(created: JsonObject, content: Buffer) {
  const grant = object(created.upload, "signed upload grant");
  const requiredHeaders = object(
    grant.requiredHeaders,
    "signed upload headers",
  );
  const response = await api.fetch(String(grant.uploadUrl), {
    method: "PUT",
    headers: Object.fromEntries(
      Object.entries(requiredHeaders).map(([key, value]) => [
        key,
        String(value),
      ]),
    ),
    data: content,
    failOnStatusCode: false,
  });
  expect(
    response.ok(),
    `object upload: ${response.status()} ${await response.text()}`,
  ).toBe(true);
}

async function complete(
  created: JsonObject,
  expectedStatus: number | null = 200,
) {
  const response = await api.post(
    `/api/v1/files/upload-requests/${String(created.uploadRequestId)}/complete`,
    {
      headers: await mutationHeaders(),
      failOnStatusCode: false,
    },
  );
  if (expectedStatus !== null)
    expect(response.status(), await response.text()).toBe(expectedStatus);
  return response;
}

test.describe.configure({ mode: "serial" });
test.beforeAll(async () => {
  const password = process.env.IKAL_DEV_ADMIN_PASSWORD;
  expect(
    password,
    "Set IKAL_DEV_ADMIN_PASSWORD for upload security QA",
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
});
test.afterAll(async () => api.dispose());

test("extension, MIME, size, and unsafe path policy fail closed", async () => {
  for (const payload of [
    {
      originalFilename: "payload.exe",
      contentType: "application/octet-stream",
      sizeBytes: 1,
      purpose: "OTHER",
    },
    {
      originalFilename: "photo.png",
      contentType: "application/pdf",
      sizeBytes: 1,
      purpose: "OTHER",
    },
    {
      originalFilename: "huge.pdf",
      contentType: "application/pdf",
      sizeBytes: 10 * 1024 * 1024 + 1,
      purpose: "OTHER",
    },
  ]) {
    const response = await api.post("/api/v1/files/upload-requests", {
      headers: await mutationHeaders(),
      data: payload,
      failOnStatusCode: false,
    });
    expect(
      [400, 422],
      `${payload.originalFilename}: ${response.status()} ${await response.text()}`,
    ).toContain(response.status());
  }

  const safe = await ticket(
    "../سيرة\\موظف.txt",
    "text/plain",
    Buffer.from("safe Arabic نص", "utf8"),
  );
  expect(String(safe.created.safeDisplayFilename)).not.toMatch(
    /[\\/\u0000-\u001f]/u,
  );
  expect(String(safe.created.safeDisplayFilename)).toContain("سيرة");
});

test("magic-byte spoofing is rejected before the file can become active", async () => {
  const spoofed = await ticket(
    "spoofed.png",
    "image/png",
    Buffer.from("<script>unsafe</script>", "utf8"),
  );
  await upload(spoofed.created, spoofed.content);
  const response = await complete(spoofed.created, 400);
  const error = object(
    object(await response.json(), "spoofed envelope").error,
    "spoofed error",
  );
  expect(error.code).toBe("upload.failed");
});

test("interrupted upload remains recoverable and signed grants are short-lived", async () => {
  const content = Buffer.from("recoverable upload", "utf8");
  const interrupted = await ticket("interrupted.txt", "text/plain", content);
  const grant = object(interrupted.created.upload, "interrupted grant");
  const remainingMs = Date.parse(String(grant.expiresAt)) - Date.now();
  expect(remainingMs).toBeGreaterThan(0);
  expect(remainingMs).toBeLessThanOrEqual(5 * 60 * 1000 + 10_000);

  const premature = await complete(interrupted.created, null);
  expect([400, 404, 409, 422, 500, 503]).toContain(premature.status());
  await upload(interrupted.created, content);
  const completed = await complete(interrupted.created);
  expect(completed.ok()).toBe(true);
});

test("expired signed upload and download URLs are rejected by object storage", async () => {
  const waitMs = Number(process.env.IKAL_E2E_SIGNED_URL_EXPIRY_WAIT_MS ?? 0);
  test.skip(
    waitMs < 1,
    "Set IKAL_E2E_SIGNED_URL_EXPIRY_WAIT_MS with short backend signed-URL TTLs",
  );

  const expiredUpload = await ticket(
    "expiry-upload.txt",
    "text/plain",
    Buffer.from("expired upload", "utf8"),
  );
  const uploadGrant = object(
    expiredUpload.created.upload,
    "expiring upload grant",
  );
  await new Promise((resolve) => setTimeout(resolve, waitMs));
  const expiredPut = await api.fetch(String(uploadGrant.uploadUrl), {
    method: "PUT",
    headers: Object.fromEntries(
      Object.entries(object(uploadGrant.requiredHeaders, "upload headers")).map(
        ([key, value]) => [key, String(value)],
      ),
    ),
    data: expiredUpload.content,
    failOnStatusCode: false,
  });
  expect([400, 401, 403], await expiredPut.text()).toContain(
    expiredPut.status(),
  );

  const content = Buffer.from("download expiry", "utf8");
  const downloadable = await ticket(
    "expiry-download.txt",
    "text/plain",
    content,
  );
  await upload(downloadable.created, content);
  const file = await data(
    await complete(downloadable.created),
    "downloadable file",
  );
  const signed = await data(
    await api.post(`/api/v1/files/${String(file.id)}/download-url`, {
      headers: await mutationHeaders(),
    }),
    "signed download",
  );
  const initial = await api.get(String(signed.downloadUrl), {
    failOnStatusCode: false,
  });
  expect(initial.ok(), await initial.text()).toBe(true);
  await new Promise((resolve) => setTimeout(resolve, waitMs));
  const expiredGet = await api.get(String(signed.downloadUrl), {
    failOnStatusCode: false,
  });
  expect([400, 401, 403], await expiredGet.text()).toContain(
    expiredGet.status(),
  );
});

for (const [prefix, expectedScan, expectedStatus] of [
  ["clean", "CLEAN", "ACTIVE"],
  ["pending", "PENDING", "PENDING"],
  ["infected", "INFECTED", "REJECTED"],
  ["failed", "FAILED", "QUARANTINED"],
] as const) {
  test(`${expectedScan} scan result produces ${expectedStatus} lifecycle state`, async () => {
    const content = Buffer.from(`${prefix} scan content`, "utf8");
    const created = await ticket(
      `${prefix}-security.txt`,
      "text/plain",
      content,
    );
    await upload(created.created, content);
    const completed = await data(
      await complete(created.created),
      `${prefix} completion`,
    );
    expect(completed.scanStatus).toBe(expectedScan);
    expect(completed.status).toBe(expectedStatus);
    const status = await data(
      await api.get(`/api/v1/files/${String(completed.id)}/scan-status`),
      `${prefix} scan status`,
    );
    expect(status.scanStatus).toBe(expectedScan);
    expect(status.status).toBe(expectedStatus);
  });
}
