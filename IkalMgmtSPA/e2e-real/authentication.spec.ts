import {
  expect,
  request,
  test,
  type APIRequestContext,
} from "@playwright/test";

type JsonObject = Record<string, unknown>;
const backend = process.env.IKAL_BACKEND_BASE_URL ?? "http://localhost:8080";
const mailpit = process.env.IKAL_MAILPIT_BASE_URL ?? "http://localhost:8025";

function unsignedJwt(claims: JsonObject): string {
  const encode = (value: JsonObject) =>
    Buffer.from(JSON.stringify(value)).toString("base64url");
  return `${encode({ alg: "none", typ: "JWT" })}.${encode(claims)}.`;
}

function text(value: unknown, label: string): string {
  expect(typeof value, label).toBe("string");
  return typeof value === "string" ? value : "";
}

test("runtime OIDC policy is a public-client PKCE contract without secrets", async () => {
  const api = await request.newContext({ baseURL: backend });
  try {
    const response = await api.get("/api/v1/runtime-config");
    expect(response.ok()).toBe(true);
    const envelope = (await response.json()) as { data: JsonObject };
    expect(envelope.data.pkceMethod).toBe("S256");
    expect(String(envelope.data.issuer)).toContain("/realms/");
    expect(String(envelope.data.authorizationEndpoint)).toContain(
      String(envelope.data.issuer),
    );
    expect(envelope.data).not.toHaveProperty("clientSecret");
  } finally {
    await api.dispose();
  }
});

for (const [label, claims] of [
  [
    "issuer",
    { iss: "https://attacker.invalid/realm", aud: "ikal-ops-api-dev" },
  ],
  [
    "audience",
    { iss: "http://localhost:18080/realms/ikal-dev", aud: "wrong-api" },
  ],
] as const) {
  test(`real backend rejects a bearer token with invalid ${label}`, async () => {
    const api = await request.newContext({
      baseURL: backend,
      extraHTTPHeaders: {
        Authorization: `Bearer ${unsignedJwt({
          sub: "invalid-test",
          exp: Math.floor(Date.now() / 1000) + 300,
          ...claims,
        })}`,
      },
    });
    try {
      expect((await api.get("/api/v1/auth/session")).status()).toBe(401);
    } finally {
      await api.dispose();
    }
  });
}

test("wrong user type is rejected by the authoritative backend session", async () => {
  const email = process.env.IKAL_DEV_CUSTOMER_EMAIL;
  const password = process.env.IKAL_DEV_CUSTOMER_PASSWORD;
  test.skip(
    !email || !password,
    "Set the seeded customer credentials for this real-backend check",
  );
  const api = await request.newContext({ baseURL: backend });
  try {
    const login = await api.post("/api/v1/auth/login", {
      data: { email, password },
    });
    expect(login.ok()).toBe(true);
    const session = await api.get("/api/v1/auth/session");
    expect([401, 403]).toContain(session.status());
  } finally {
    await api.dispose();
  }
});

test("logout revokes the real backend session and clears private browser caches", async ({
  browser,
}) => {
  const email = process.env.IKAL_DEV_ADMIN_EMAIL ?? "admin@ikal.test";
  const password = process.env.IKAL_DEV_ADMIN_PASSWORD;
  test.skip(
    !password,
    "Set IKAL_DEV_ADMIN_PASSWORD for the logout lifecycle check",
  );
  const login = await request.newContext({ baseURL: backend });
  try {
    expect(
      (
        await login.post("/api/v1/auth/login", { data: { email, password } })
      ).ok(),
    ).toBe(true);
    const context = await browser.newContext({
      storageState: await login.storageState(),
    });
    try {
      const page = await context.newPage();
      await page.goto("/dashboard");
      await expect(
        page.getByRole("button", { name: /Sign out|تسجيل الخروج/u }),
      ).toBeVisible();
      await page.evaluate(
        'caches.open("ikal-ifm-auth-test").then((cache) => cache.put("/private-test", new Response("private")))',
      );
      await page
        .getByRole("button", { name: /Sign out|تسجيل الخروج/u })
        .click();
      await expect(page).toHaveURL(/\/auth\/login/u);
      const remainingPrivateCaches = await page.evaluate<string[]>(
        'caches.keys().then((keys) => keys.filter((key) => key.startsWith("ikal-ifm-")))',
      );
      expect(remainingPrivateCaches).toEqual([]);
      expect(
        (await context.request.get(`${backend}/api/v1/auth/session`)).status(),
      ).toBe(401);
    } finally {
      await context.close();
    }
  } finally {
    await login.dispose();
  }
});

async function latestMailpitResetToken(mailbox: string): Promise<string> {
  const mail = await request.newContext({ baseURL: mailpit });
  try {
    await expect
      .poll(async () => {
        const result = (await (
          await mail.get(
            `/api/v1/search?query=${encodeURIComponent(`to:${mailbox}`)}`,
          )
        ).json()) as { messages?: JsonObject[] };
        return result.messages?.length ?? 0;
      })
      .toBeGreaterThan(0);
    const search = (await (
      await mail.get(
        `/api/v1/search?query=${encodeURIComponent(`to:${mailbox}`)}`,
      )
    ).json()) as { messages: JsonObject[] };
    const id = text(search.messages[0]?.ID, "Mailpit message ID");
    const message = (await (
      await mail.get(`/api/v1/message/${id}`)
    ).json()) as JsonObject;
    const body = `${text(message.Text ?? "", "Mailpit text body")} ${text(
      message.HTML ?? "",
      "Mailpit HTML body",
    )}`;
    const token = /[A-Za-z0-9_-]{40,512}/u.exec(body)?.[0];
    expect(token, "single-use reset token delivered to Mailpit").toBeTruthy();
    return token ?? "";
  } finally {
    await mail.dispose();
  }
}

test("Mailpit reset is single-use and revokes the previous real session", async () => {
  const email = process.env.IKAL_RESET_TEST_EMAIL;
  const oldPassword = process.env.IKAL_RESET_TEST_PASSWORD;
  test.skip(
    !email || !oldPassword,
    "Set the dedicated reset-test account credentials",
  );
  const session: APIRequestContext = await request.newContext({
    baseURL: backend,
  });
  const reset = await request.newContext({ baseURL: backend });
  let resetCompleted = false;
  try {
    expect(
      (
        await session.post("/api/v1/auth/login", {
          data: { email, password: oldPassword },
        })
      ).ok(),
    ).toBe(true);
    resetCompleted = true;
    expect(
      (
        await reset.post("/api/v1/auth/password-reset/request", {
          data: { email },
        })
      ).ok(),
    ).toBe(true);
    const token = await latestMailpitResetToken(email ?? "");
    const newPassword = `Ikal-Reset-${String(Date.now())}!`;
    expect(
      (
        await reset.post("/api/v1/auth/password-reset/confirm", {
          data: { email, token, newPassword },
        })
      ).ok(),
    ).toBe(true);
    expect((await session.get("/api/v1/auth/session")).status()).toBe(401);
    expect(
      (
        await reset.post("/api/v1/auth/password-reset/confirm", {
          data: { email, token, newPassword },
        })
      ).status(),
    ).toBe(409);
  } finally {
    if (resetCompleted && email && oldPassword) {
      try {
        await reset.post("/api/v1/auth/password-reset/request", {
          data: { email },
        });
        const restoreToken = await latestMailpitResetToken(email);
        await reset.post("/api/v1/auth/password-reset/confirm", {
          data: { email, token: restoreToken, newPassword: oldPassword },
        });
      } catch {
        // The dedicated account may require operator restoration if its provider is unavailable.
      }
    }
    await session.dispose();
    await reset.dispose();
  }
});
