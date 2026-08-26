import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { developmentProfileFeatureFlags } from "@shared/config/feature-flags";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { buildNavigationItems } from "@routes/navigation-catalog";
import { RolesClient } from "./api";
import {
  requireRoleMutationConfirmation,
  roleMutationPolicy,
} from "./mutation-safety";
import { reconcileAfterRoleChange } from "./session-refresh";
import { roleAccessRefreshPolicy } from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Roles mutation contracts", () => {
  it("uses exact create/update routes without mutation retry", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new RolesClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    await client.create({
      ikalCompanyId: "company",
      code: "ops.manager",
      nameEn: "Operations Manager",
      nameAr: "مدير العمليات",
    });
    await client.update("role/id", {
      status: "INACTIVE",
      statusReason: "restructure",
    });
    await client.activate("role/id");
    await client.deactivate("role/id");
    expect(request).toHaveBeenCalledTimes(4);
    expect(request.mock.calls[0]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("createRole"),
        method: "POST",
        retryMode: "none",
      }),
    );
    expect(request.mock.calls[1]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("updateRole", { path: { id: "role/id" } }),
        method: "PATCH",
        retryMode: "none",
      }),
    );
    expect(request.mock.calls[2]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("activateRole", {
          path: { id: "role/id" },
        }),
        method: "POST",
        retryMode: "none",
      }),
    );
    expect(request.mock.calls[3]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("deactivateRole", {
          path: { id: "role/id" },
        }),
        method: "POST",
        retryMode: "none",
      }),
    );
  });

  it("requires company match, confirmation and deactivation reason", () => {
    const confirm = vi.fn(() => true);
    expect(
      requireRoleMutationConfirmation(
        {
          action: "update",
          roleId: "role",
          targetCompanyId: "other",
          currentCompanyId: "company",
          reason: null,
        },
        confirm,
      ),
    ).toBe(false);
    expect(
      requireRoleMutationConfirmation(
        {
          action: "deactivate",
          roleId: "role",
          targetCompanyId: "company",
          currentCompanyId: "company",
          reason: "  restructure  ",
        },
        confirm,
      ),
    ).toBe(true);
    expect(confirm).toHaveBeenCalledWith(
      expect.objectContaining({ reason: "restructure" }),
    );
  });

  it("records stable-code and permission-assignment boundaries", () => {
    expect(roleMutationPolicy).toEqual({
      codeAfterCreate: "immutable-backend-contract",
      duplicate: "unsupported-no-backend-operation",
      permissionAssignments: "implemented-role-detail-contract",
      automaticRetry: false,
      duplicateSubmission: "disable-while-pending",
      conflict: "reload-latest-and-require-explicit-reapply",
      dangerousChanges: "explicit-confirmation-required",
      riskClassification: "approved-high-risk-catalogue-only",
      impactPreview: "unsupported-no-backend-projection",
    });
  });

  it("invalidates role/access projections and refreshes current session", async () => {
    const invalidateQueries = vi.fn(() => Promise.resolve());
    const refreshCurrentSession = vi.fn(() => Promise.resolve());
    expect(
      await reconcileAfterRoleChange(
        { invalidateQueries } as never,
        scope,
        refreshCurrentSession,
      ),
    ).toBe("current-session-refreshed-impact-unknown");
    expect(invalidateQueries).toHaveBeenCalledTimes(3);
    expect(refreshCurrentSession).toHaveBeenCalledOnce();
    expect(roleAccessRefreshPolicy.rebuildNavigationFromSession).toBe(true);
  });

  it("uses generated permission catalogue and assignment paths", () => {
    const roleId = "00000000-0000-4000-8000-000000000025";
    const permissionId = "00000000-0000-4000-8000-000000000026";
    expect(
      generatedOperationPath("assignRolePermission", { path: { id: roleId } }),
    ).toMatch(/roles\/.+\/permissions$/u);
    expect(
      generatedOperationPath("removeRolePermission", {
        path: { id: roleId, permissionId },
      }),
    ).toContain(permissionId);
    expect(generatedOperationPath("getPermissions")).toMatch(/permissions$/u);
    expect(generatedOperationPath("getRole", { path: { id: roleId } })).toContain(
      roleId,
    );
    expect(
      generatedOperationPath("updateRole", { path: { id: roleId } }),
    ).toContain(roleId);
  });

  it("rebuilds navigation from the refreshed session permission set", () => {
    const company = "00000000-0000-4000-8000-000000000025";
    const session = (
      permissions: readonly string[],
    ): CurrentUserSession =>
      Object.freeze({
        userId: company,
        ikalCompanyId: company,
        userType: "INTERNAL",
        status: "ACTIVE",
        mfaEnabled: false,
        effectivePermissions: Object.freeze([...permissions]),
        resolvedScopes: Object.freeze([
          { type: "IKAL_COMPANY", resourceId: company },
        ]),
      }) as CurrentUserSession;
    const before = buildNavigationItems(
      developmentProfileFeatureFlags,
      session([Permission.SecurityRoleRead]),
    );
    expect(before.some((item) => item.path === "/security/roles")).toBe(true);
    expect(before.some((item) => item.path === "/security/users")).toBe(false);
    const after = buildNavigationItems(
      developmentProfileFeatureFlags,
      session([Permission.SecurityRoleRead, Permission.SecurityUserRead]),
    );
    expect(after.some((item) => item.path === "/security/users")).toBe(true);
  });
});
