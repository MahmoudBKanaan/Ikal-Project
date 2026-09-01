import { ApiContractError } from "@shared/api/contracts/api-response";

import { Permission } from "@shared/permissions/permission-catalogue";
import { parseCurrentUserSession } from "./auth-contracts";

describe("IFM authentication contracts", () => {
  it("loads the authoritative session projection", () => {
    expect(
      parseCurrentUserSession({
        userId: "u",
        ikalCompanyId: "c",
        ikalCompanyNameEn: "Ikal",
        ikalCompanyNameAr: "إيكال",
        userType: "INTERNAL",
        status: "ACTIVE",
        mfaEnabled: true,
        devControlsAvailable: false,
        effectivePermissions: [Permission.BrandRead],
        resolvedScopes: [
          {
            type: "BRAND",
            resourceId: "00000000-0000-4000-8000-000000000002",
            nameEn: "Luqma",
            nameAr: "لقمة",
          },
        ],
      }),
    ).toMatchObject({
      userType: "INTERNAL",
      status: "ACTIVE",
      ikalCompanyNameEn: "Ikal",
      ikalCompanyNameAr: "إيكال",
      resolvedScopes: [
        expect.objectContaining({
          type: "BRAND",
          nameEn: "Luqma",
          nameAr: "لقمة",
        }),
      ],
    });
  });

  it("drops unknown and stale permission codes from the session projection", () => {
    expect(
      parseCurrentUserSession({
        userId: "u",
        ikalCompanyId: "c",
        userType: "INTERNAL",
        status: "ACTIVE",
        mfaEnabled: true,
        devControlsAvailable: false,
        effectivePermissions: [
          Permission.BrandRead,
          "crm.customer.export",
          "invented.super.admin",
        ],
        resolvedScopes: [],
      }).effectivePermissions,
    ).toEqual([Permission.BrandRead]);
  });

  it("rejects a non-INTERNAL session projection", () => {
    expect(() => parseCurrentUserSession({ userType: "EMPLOYEE" })).toThrow(
      ApiContractError,
    );
  });
});
