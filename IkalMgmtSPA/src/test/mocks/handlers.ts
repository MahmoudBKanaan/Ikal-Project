import { delay, http, HttpResponse } from "msw";

import { emptyUsersResponse } from "./fixtures/security";
import { apiSuccess } from "./contracts";

const loginFailure = (status: number) =>
  HttpResponse.json(
    {
      success: false,
      data: null,
      error: {
        code: "SAFE_FAILURE",
        message: "Safe failure",
        messageAr: null,
        details: [],
        fieldErrors: [],
      },
      meta: apiSuccess(null).meta,
    },
    { status },
  );

export const handlers = [
  http.get("*/actuator/health/readiness", () =>
    HttpResponse.json({ status: "UP" }),
  ),
  http.get("*/api/v1/runtime-config", () =>
    HttpResponse.json(
      apiSuccess({
        issuer: "http://localhost:18080/realms/ikal-dev",
        managementClientId: "ikal-management-spa",
        authorizationEndpoint:
          "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/auth",
        tokenEndpoint:
          "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/token",
        endSessionEndpoint:
          "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/logout",
        pkceMethod: "S256",
        availableModules: Object.keys(developmentModules),
      }),
    ),
  ),
  http.get("*/api/v1/security/users", async () => {
    await delay(25);
    return HttpResponse.json(emptyUsersResponse);
  }),
  http.get("*/api/v1/auth/session", () =>
    HttpResponse.json(
      apiSuccess({
        userId: "synthetic-user",
        ikalCompanyId: "synthetic-company",
        userType: "INTERNAL",
        status: "ACTIVE",
        mfaEnabled: true,
        devControlsAvailable: false,
        effectivePermissions: [],
        resolvedScopes: [],
      }),
    ),
  ),
  http.post("*/api/v1/auth/password-reset/request", async ({ request }) => {
    const body = (await request.json()) as { email?: string };
    const status =
      body.email === "denied-reset@example.invalid"
        ? 403
        : body.email === "expired-reset@example.invalid"
          ? 401
          : body.email === "failure-reset@example.invalid"
            ? 500
            : null;
    return status === null
      ? HttpResponse.json(apiSuccess({ accepted: true }))
      : loginFailure(status);
  }),
  http.post("*/api/v1/auth/password-reset/confirm", () =>
    HttpResponse.json(apiSuccess({ confirmed: true })),
  ),
];

const developmentModules = {
  dashboardAggregate: true,
  menuList: true,
  ordersBoard: true,
  customerList: true,
  settings: true,
};
