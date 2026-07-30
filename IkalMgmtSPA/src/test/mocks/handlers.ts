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
  http.get("*/api/v1/security/users", async () => {
    await delay(25);
    return HttpResponse.json(emptyUsersResponse);
  }),
  http.post("*/api/v1/auth/login", async ({ request }) => {
    const body = (await request.json()) as { email?: string };
    if (body.email === "denied@example.invalid") return loginFailure(403);
    if (body.email === "expired@example.invalid") return loginFailure(401);
    if (body.email === "failure@example.invalid") return loginFailure(500);
    return HttpResponse.json(
      apiSuccess({
        userId: "synthetic-user",
        ikalCompanyId: "synthetic-company",
        userType: "INTERNAL",
        mfaRequired: false,
        passwordResetRequired: false,
      }),
    );
  }),
  http.get("*/api/v1/auth/session", () =>
    HttpResponse.json(
      apiSuccess({
        userId: "synthetic-user",
        ikalCompanyId: "synthetic-company",
        userType: "INTERNAL",
        status: "ACTIVE",
        mfaEnabled: true,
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
  http.post("*/api/v1/auth/otp/whatsapp/request", async ({ request }) => {
    const body = (await request.json()) as { phone?: string };
    if (body.phone === "+966500000001") return loginFailure(403);
    if (body.phone === "+966500000002") return loginFailure(401);
    if (body.phone === "+966500000003") return loginFailure(500);
    return HttpResponse.json(
      apiSuccess({
        verificationId: "00000000-0000-4000-8000-000000000003",
        expiresAt: "2030-01-01T12:00:00Z",
      }),
    );
  }),
  http.post("*/api/v1/auth/otp/whatsapp/verify", () =>
    HttpResponse.json(
      apiSuccess({
        userId: "customer-user",
        customerId: "customer",
        ikalCompanyId: "company",
        passwordResetRequired: false,
      }),
    ),
  ),
];
