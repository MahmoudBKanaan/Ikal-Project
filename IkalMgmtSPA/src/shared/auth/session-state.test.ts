import type { CurrentUserSession, LoginResponse } from "./auth-contracts";
import { loginDisposition, sessionDisposition } from "./session-state";

const login = {
  userId: "u",
  ikalCompanyId: "c",
  userType: "INTERNAL",
  mfaRequired: false,
  passwordResetRequired: false,
} satisfies LoginResponse;
const session = {
  userId: "u",
  ikalCompanyId: "c",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  effectivePermissions: ["orders.order.read"],
  resolvedScopes: [{ type: "BRAND", resourceId: "b" }],
} satisfies CurrentUserSession;

describe("authentication state handling", () => {
  it("maps required and terminal states explicitly", () => {
    expect(loginDisposition({ ...login, passwordResetRequired: true })).toBe(
      "password-reset-required",
    );
    expect(loginDisposition({ ...login, mfaRequired: true })).toBe(
      "mfa-required",
    );
    expect(sessionDisposition({ ...session, status: "DISABLED" })).toBe(
      "disabled",
    );
    expect(
      sessionDisposition(session, { type: "BRAND", resourceId: "revoked" }),
    ).toBe("scope-revoked");
  });
});
