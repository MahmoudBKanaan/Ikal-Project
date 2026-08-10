import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { RolesClient } from "./api";
import {
  requireRoleMutationConfirmation,
  roleMutationPolicy,
} from "./mutation-safety";
import { reconcileAfterRoleChange } from "./session-refresh";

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
    expect(request).toHaveBeenCalledTimes(2);
    expect(request.mock.calls[0]?.[0]).toEqual(
      expect.objectContaining({
        path: "/api/v1/security/roles",
        method: "POST",
        retryMode: "none",
      }),
    );
    expect(request.mock.calls[1]?.[0]).toEqual(
      expect.objectContaining({
        path: "/api/v1/security/roles/role%2Fid",
        method: "PATCH",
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
  });
});
