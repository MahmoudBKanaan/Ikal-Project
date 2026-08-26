import { ApiContractError } from "@shared/api/contracts/api-response";

import { parseCurrentUserSession } from "@shared/auth/auth-contracts";
import { Permission } from "@shared/permissions/permission-catalogue";

import {
  Scope,
  generatedScopeTypes,
  isScopeResourceId,
  isScopeType,
  parseScopeRecord,
  scopeType,
} from "./scope-catalogue";

describe("generated scope catalogue", () => {
  it("exposes the eight canonical types", () => {
    expect(generatedScopeTypes).toEqual([
      Scope.IkalCompany,
      Scope.LegalEntity,
      Scope.Brand,
      Scope.Outlet,
      Scope.Kitchen,
      Scope.Department,
      Scope.SalesChannel,
      Scope.Self,
    ]);
    expect(generatedScopeTypes).toHaveLength(8);
    expect(scopeType("BRAND")).toBe(Scope.Brand);
  });

  it("fails closed for unknown types and non-UUID resource IDs", () => {
    expect(isScopeType("COMPANY")).toBe(false);
    expect(isScopeType("BRANCH")).toBe(false);
    expect(isScopeResourceId("brand-1")).toBe(false);
    expect(isScopeResourceId("00000000-0000-0000-0000-000000000001")).toBe(
      true,
    );
    expect(() =>
      parseScopeRecord({ type: "INVENTED", resourceId: "x" }),
    ).toThrow(/fail closed/);
    expect(() =>
      parseScopeRecord({
        type: Scope.Brand,
        resourceId: "not-a-uuid",
      }),
    ).toThrow(/resourceId/);
    expect(
      parseScopeRecord({
        type: Scope.IkalCompany,
        resourceId: "00000000-0000-0000-0000-000000000001",
      }),
    ).toEqual({
      type: Scope.IkalCompany,
      resourceId: "00000000-0000-0000-0000-000000000001",
    });
    expect(() => {
      // @ts-expect-error unknown scope types are not ScopeType
      scopeType("INVENTED");
    }).toThrow(/fail closed/);
  });

  it("rejects session scopes outside the generated allowlist", () => {
    const base = {
      userId: "u",
      ikalCompanyId: "c",
      userType: "INTERNAL" as const,
      status: "ACTIVE" as const,
      mfaEnabled: true,
      effectivePermissions: [Permission.BrandRead],
    };
    expect(
      parseCurrentUserSession({
        ...base,
        resolvedScopes: [
          {
            type: Scope.Brand,
            resourceId: "00000000-0000-4000-8000-000000000002",
          },
        ],
      }).resolvedScopes,
    ).toEqual([
      {
        type: Scope.Brand,
        resourceId: "00000000-0000-4000-8000-000000000002",
      },
    ]);
    expect(() =>
      parseCurrentUserSession({
        ...base,
        resolvedScopes: [
          {
            type: "INVENTED",
            resourceId: "00000000-0000-4000-8000-000000000002",
          },
        ],
      }),
    ).toThrow(ApiContractError);
    expect(() =>
      parseCurrentUserSession({
        ...base,
        resolvedScopes: [{ type: Scope.Brand, resourceId: "b" }],
      }),
    ).toThrow(ApiContractError);
  });
});
