import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { ScopesClient } from "./api";
import {
  requireScopeAssignmentConfirmation,
  scopeAssignmentPolicy,
} from "./mutation-safety";
import { reconcileAfterScopeAssignment } from "./session-refresh";

const id = "00000000-0000-4000-8000-000000000001";
const targetId = "00000000-0000-4000-8000-000000000002";

describe("Permission Scopes API", () => {
  it("uses the exact catalogue route, encoded server search, and safe-read retry", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ScopesClient(
      { request } as unknown as HttpTransport,
      () => "ar",
    );
    await client.list(" الرياض / Riyadh ");
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "security.scopes.list",
        path: "/api/v1/security/scopes?q=%D8%A7%D9%84%D8%B1%D9%8A%D8%A7%D8%B6%20%2F%20Riyadh",
        locale: "ar",
        method: "GET",
        retryMode: "safe-read",
      }),
    );
  });

  it("uses the exact user assignment route without mutation retry", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ScopesClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    await client.assignToUser("user/id", id);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: "/api/v1/security/users/user%2Fid/scopes",
        method: "POST",
        body: JSON.stringify({ accessScopeId: id }),
        retryMode: "none",
      }),
    );
  });

  it("requires company, audit, and separate company-wide acknowledgement", () => {
    const confirm = vi.fn(() => true);
    const accessScope = {
      accessScopeId: id,
      companyId: id,
      scopeType: "IKAL_COMPANY",
      targetId,
      name: { en: "Company", ar: "الشركة" },
    } as const;
    expect(
      requireScopeAssignmentConfirmation(
        {
          userId: targetId,
          targetCompanyId: id,
          currentCompanyId: id,
          accessScope,
          auditAcknowledged: true,
          companyWideBroadeningAcknowledged: false,
        },
        confirm,
      ),
    ).toBe(false);
    expect(
      requireScopeAssignmentConfirmation(
        {
          userId: targetId,
          targetCompanyId: id,
          currentCompanyId: id,
          accessScope,
          auditAcknowledged: true,
          companyWideBroadeningAcknowledged: true,
        },
        confirm,
      ),
    ).toBe(true);
    expect(confirm).toHaveBeenCalledOnce();
  });

  it("records authoritative and unsupported behavior boundaries", () => {
    expect(scopeAssignmentPolicy).toMatchObject({
      authorization: "backend-final-never-selected-ui-scope",
      hierarchy: "unsupported-no-relationship-projection",
      inheritedAccess: "implemented-effective-access-projection",
      removal: "implemented-delete-endpoint",
      companyWideBroadening: "separate-explicit-acknowledgement",
      automaticRetry: false,
    });
  });

  it("invalidates all scoped state and refreshes the current session", async () => {
    const invalidateQueries = vi.fn(() => Promise.resolve());
    const refreshCurrentSession = vi.fn(() => Promise.resolve());
    expect(
      await reconcileAfterScopeAssignment(
        { invalidateQueries } as never,
        refreshCurrentSession,
      ),
    ).toBe("all-scoped-caches-invalidated-session-refreshed");
    expect(invalidateQueries).toHaveBeenCalledWith({ refetchType: "active" });
    expect(refreshCurrentSession).toHaveBeenCalledOnce();
  });
});
