/// <reference lib="dom" />

import { expect, test, type Page } from "@playwright/test";

type JsonObject = Record<string, unknown>;

const browserOrigin = process.env.IKAL_IFM_BASE_URL ?? "http://localhost:6002";
const adminUsername =
  process.env.IKAL_DEV_ADMIN_USERNAME ?? "dev.admin@ikal.test";
const adminPassword = process.env.IKAL_DEV_ADMIN_PASSWORD;

function object(value: unknown, label: string): JsonObject {
  expect(value, label).not.toBeNull();
  expect(typeof value, label).toBe("object");
  expect(Array.isArray(value), label).toBe(false);
  return value as JsonObject;
}

function rows(value: unknown): JsonObject[] {
  if (Array.isArray(value)) return value as JsonObject[];
  const page = object(value, "page");
  return Array.isArray(page.content) ? (page.content as JsonObject[]) : [];
}

async function signIn(page: Page): Promise<void> {
  expect(
    adminPassword,
    "Set IKAL_DEV_ADMIN_PASSWORD for cashier order verification",
  ).toBeTruthy();
  await page.goto(`${browserOrigin}/auth/login`);
  await page
    .getByRole("button", {
      name: /Continue to sign in|المتابعة إلى تسجيل الدخول/u,
    })
    .click();
  await page.waitForURL(/\/realms\/ikal-dev\/protocol\/openid-connect\/auth/u);
  await page.locator("#username").fill(adminUsername);
  await page.locator("#password").fill(adminPassword ?? "");
  await page.locator("#kc-login").click();
  await page.waitForURL(/\/dashboard(?:\?|$)/u);
}

async function browserRequest(
  page: Page,
  path: string,
  request?: { readonly method: "POST"; readonly data: JsonObject },
): Promise<{
  readonly ok: boolean;
  readonly status: number;
  readonly body: unknown;
}> {
  return page.evaluate(
    async ({ path, request }) => {
      const sessionModulePath =
        "/src/shared/api/client/session-strategy.ts" as string;
      const environmentModulePath =
        "/src/shared/config/environment.ts" as string;
      const [{ browserSessionStrategy }, { environment }] = await Promise.all([
        import(sessionModulePath),
        import(environmentModulePath),
      ]);
      const xsrf = document.cookie
        .split(";")
        .map((entry) => entry.trim().split("=", 2))
        .find(([name]) => name === "XSRF-TOKEN")?.[1];
      const headers = new Headers({
        Accept: "application/json",
        "Accept-Language": "en",
        ...(request === undefined
          ? {}
          : {
              "Content-Type": "application/json",
              "Idempotency-Key": crypto.randomUUID(),
              ...(xsrf === undefined
                ? {}
                : { "X-XSRF-TOKEN": decodeURIComponent(xsrf) }),
            }),
      });
      await browserSessionStrategy.authorize(headers, request?.method ?? "GET");
      const response = await fetch(new URL(path, environment.apiBaseUrl), {
        credentials: browserSessionStrategy.credentials,
        headers,
        ...(request === undefined
          ? {}
          : { method: request.method, body: JSON.stringify(request.data) }),
      });
      return {
        ok: response.ok,
        status: response.status,
        body: await response.json(),
      };
    },
    { path, request },
  );
}

function responseData(
  response: {
    readonly ok: boolean;
    readonly status: number;
    readonly body: unknown;
  },
  label: string,
) {
  expect(
    response.ok,
    `${label}: ${String(response.status)} ${JSON.stringify(response.body)}`,
  ).toBe(true);
  const envelope = object(response.body, `${label} envelope`);
  expect(envelope.success, label).toBe(true);
  return envelope.data;
}

test("a cashier order creates a durable thermal bill job", async ({ page }) => {
  await signIn(page);

  const session = object(
    await responseData(
      await browserRequest(page, "/api/v1/auth/session"),
      "session",
    ),
    "session",
  );
  const companyId = String(session.ikalCompanyId);
  const outlets = rows(
    await responseData(
      await browserRequest(
        page,
        `/api/v1/outlets?ikalCompanyId=${encodeURIComponent(companyId)}&page=0&size=100`,
      ),
      "outlets",
    ),
  ).filter((outlet) => outlet.status === "ACTIVE");

  let selected:
    { readonly outlet: JsonObject; readonly item: JsonObject } | undefined;
  for (const outlet of outlets) {
    const brandId = String(outlet.brandId);
    const outletId = String(outlet.id);
    const menu = object(
      await responseData(
        await browserRequest(
          page,
          `/api/v1/orders/cashier-menu?brandId=${encodeURIComponent(brandId)}&outletId=${encodeURIComponent(outletId)}&locale=en`,
        ),
        "cashier menu",
      ),
      "cashier menu",
    );
    const items = Array.isArray(menu.items) ? (menu.items as JsonObject[]) : [];
    if (items.length > 0) {
      selected = { outlet, item: items[0] ?? {} };
      break;
    }
  }
  expect(selected, "an active outlet with a cashier item").toBeDefined();

  const chooseRequired = (groups: unknown): string[] => {
    if (!Array.isArray(groups)) return [];
    return (groups as JsonObject[]).flatMap((group) => {
      const minimum = Number(group.minSelections ?? 0);
      const options = [group.modifiers, group.options].find(Array.isArray) as
        JsonObject[] | undefined;
      return (options ?? [])
        .slice(0, minimum)
        .map((option) => String(option.id));
    });
  };
  const create = await browserRequest(page, "/api/v1/orders", {
    method: "POST",
    data: {
      brandId: String(selected?.outlet.brandId),
      outletId: String(selected?.outlet.id),
      orderType: "DINE_IN",
      paymentMethod: "CASH",
      customerNote: "Automated cashier order and thermal bill verification",
      items: [
        {
          menuItemId: String(selected?.item.id),
          quantity: 1,
          modifierIds: chooseRequired(selected?.item.modifierGroups),
          specificationOptionIds: chooseRequired(selected?.item.specifications),
        },
      ],
    },
  });
  const order = object(await responseData(create, "create order"), "order");
  expect(order.id).toEqual(expect.any(String));
  expect(order.orderNumber).toEqual(expect.any(String));
  expect(object(order.payment, "payment").status).toBe("INITIATED");
  const billPrint = object(order.billPrint, "bill print");
  expect(billPrint.jobId).toEqual(expect.any(String));
  expect(["QUEUED", "RETRYING", "PRINTED", "WAITING_FOR_PRINTER"]).toContain(
    billPrint.status,
  );
});
