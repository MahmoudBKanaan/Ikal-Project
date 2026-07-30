import { ApiContractError } from "@shared/api/contracts/api-response";

import {
  parseCurrentUserSession,
  parseLoginResponse,
  requireInternalLogin,
} from "./auth-contracts";

describe("IFM authentication contracts", () => {
  it("accepts an INTERNAL login and rejects other valid identity types", () => {
    const base = {
      userId: "u",
      ikalCompanyId: "c",
      mfaRequired: true,
      passwordResetRequired: false,
    };
    expect(
      requireInternalLogin(
        parseLoginResponse({ ...base, userType: "INTERNAL" }),
      ).userType,
    ).toBe("INTERNAL");
    expect(() =>
      requireInternalLogin(
        parseLoginResponse({ ...base, userType: "CUSTOMER" }),
      ),
    ).toThrow(ApiContractError);
  });

  it("loads the authoritative session projection", () => {
    expect(
      parseCurrentUserSession({
        userId: "u",
        ikalCompanyId: "c",
        userType: "INTERNAL",
        status: "ACTIVE",
        mfaEnabled: true,
        effectivePermissions: ["brand.read"],
        resolvedScopes: [{ type: "BRAND", resourceId: "b" }],
      }),
    ).toMatchObject({ userType: "INTERNAL", status: "ACTIVE" });
  });

  it("rejects a non-INTERNAL session projection", () => {
    expect(() => parseCurrentUserSession({ userType: "EMPLOYEE" })).toThrow(
      ApiContractError,
    );
  });
});
