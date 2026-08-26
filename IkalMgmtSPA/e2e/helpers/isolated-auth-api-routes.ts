import type { Page, Route } from "@playwright/test";

const e2eMeta = {
  requestId: "e2e-request",
  timestamp: "2030-01-01T00:00:00Z",
  locale: "en",
  direction: "LTR",
};

const success = (data: unknown) => ({
  success: true,
  data,
  error: null,
  meta: e2eMeta,
});

const failureBody = {
  success: false,
  data: null,
  error: {
    code: "SAFE_FAILURE",
    message: "Safe failure",
    messageAr: null,
    details: [],
    fieldErrors: [],
  },
  meta: e2eMeta,
};

/**
 * Playwright-process intercept for UI auth journeys. This is not an SPA/Vite/MSW
 * runtime. Application startup paths must not serve these payloads.
 */
export async function installIsolatedAuthApiRoutes(page: Page): Promise<void> {
  await page.route("**/api/v1/auth/**", async (route: Route) => {
    const request = route.request();
    if (request.method() === "OPTIONS") {
      await route.fulfill({ status: 204 });
      return;
    }

    const path = new URL(request.url()).pathname;
    const raw = request.postData() ?? "";
    const body =
      raw.length === 0 ? {} : (JSON.parse(raw) as Record<string, unknown>);

    let status = 200;
    let data: unknown;
    if (path === "/api/v1/auth/session") {
      data = {
        userId: "synthetic-user",
        ikalCompanyId: "synthetic-company",
        userType: "INTERNAL",
        status: "ACTIVE",
        mfaEnabled: true,
        effectivePermissions: [],
        resolvedScopes: [],
      };
    } else if (path === "/api/v1/auth/password-reset/request") {
      const failures: Record<string, number> = {
        "denied-reset@example.invalid": 403,
        "expired-reset@example.invalid": 401,
        "failure-reset@example.invalid": 500,
      };
      status = failures[String(body.email)] ?? 200;
      data = { accepted: true };
    } else if (path === "/api/v1/auth/password-reset/confirm") {
      data = { confirmed: true };
    } else {
      await route.continue();
      return;
    }

    await route.fulfill({
      status,
      contentType: "application/json",
      body: JSON.stringify(status === 200 ? success(data) : failureBody),
    });
  });
}
