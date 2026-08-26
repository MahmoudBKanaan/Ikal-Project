import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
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
    await client.get(id);
    await client.list(" الرياض / Riyadh ");
    expect(request).toHaveBeenNthCalledWith(
      1,
      expect.objectContaining({
        operationKey: "security.scopes.detail",
        path: generatedOperationPath("getScope", { path: { id } }),
        locale: "ar",
        method: "GET",
        retryMode: "safe-read",
      }),
    );
    expect(request).toHaveBeenNthCalledWith(
      2,
      expect.objectContaining({
        operationKey: "security.scopes.list",
        path: generatedOperationPath("listAccessScopes", {
          query: { q: "الرياض / Riyadh" },
        }),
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
        path: generatedOperationPath("assignScope", {
          path: { userId: "user/id" },
        }),
        method: "POST",
        body: JSON.stringify({ accessScopeId: id }),
        retryMode: "none",
      }),
    );
  });

  it("uses the exact user removal route without mutation retry", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ScopesClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    await client.removeFromUser(targetId, id);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("removeScope", {
          path: { userId: targetId, scopeId: id },
        }),
        method: "DELETE",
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
      hierarchy: "exact-scope-only-no-implicit-parent-inheritance",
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
