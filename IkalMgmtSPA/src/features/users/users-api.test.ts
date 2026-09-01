import { afterEach, describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import {
  loadEffectiveAccess,
  loadUser,
  loadUserSessions,
  UsersClient,
} from "./api";
import { criticalAccessDecision } from "./critical-access-safety";
import {
  isTechnicalRoleCode,
  technicalRoleWouldImplyUnrelatedHrFinance,
} from "./privilege-policy";
import {
  requireUserMutationConfirmation,
  usersMutationPolicy,
} from "./mutation-safety";
import { reconcileAfterUserAccessChange } from "./session-refresh";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

afterEach(() => {
  vi.clearAllMocks();
});

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Users mutation contracts", () => {
  it("uses the exact detail, effective-access, and session read contracts", async () => {
    const userId = "00000000-0000-4000-8000-000000000001";
    const user = {
      id: userId,
      ikalCompanyId: userId,
      displayName: "Selected User",
      maskedEmail: "s***@example.invalid",
      maskedPhone: null,
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: true,
    };
    const effectiveAccess = {
      userId,
      ikalCompanyId: userId,
      effectivePermissions: ["security.user.read"],
      resolvedScopes: [{ type: "IKAL_COMPANY", resourceId: userId }],
    };
    vi.mocked(apiRequest)
      .mockImplementationOnce(
        (options) =>
          Promise.resolve({ data: options.parseData(user) }) as never,
      )
      .mockImplementationOnce(
        (options) =>
          Promise.resolve({
            data: options.parseData(effectiveAccess),
          }) as never,
      )
      .mockImplementationOnce(
        (options) => Promise.resolve({ data: options.parseData([]) }) as never,
      );

    await expect(loadUser("en", userId)).resolves.toMatchObject({ id: userId });
    await expect(loadEffectiveAccess("en", userId)).resolves.toMatchObject({
      userId,
      effectivePermissions: ["security.user.read"],
    });
    await expect(loadUserSessions("en", userId)).resolves.toEqual([]);

    expect(apiRequest).toHaveBeenNthCalledWith(
      1,
      expect.objectContaining({
        path: generatedOperationPath("getUser", { path: { id: userId } }),
        retryMode: "safe-read",
      }),
    );
    expect(apiRequest).toHaveBeenNthCalledWith(
      2,
      expect.objectContaining({
        path: generatedOperationPath("effectiveAccess", {
          path: { userId },
        }),
        retryMode: "safe-read",
      }),
    );
    expect(apiRequest).toHaveBeenNthCalledWith(
      3,
      expect.objectContaining({
        path: generatedOperationPath("listUserSessions", {
          path: { id: userId },
        }),
        retryMode: "safe-read",
      }),
    );
  });

  it("uses exact implemented routes and never retries mutations", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new UsersClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    await client.provisionInternal({
      email: "synthetic@example.invalid",
      displayName: "Synthetic Admin",
      userType: "INTERNAL",
      temporaryPassword: "synthetic-temporary-password",
    });
    await client.update("user/id", { displayName: "Updated" });
    await client.disable("user/id", "security review");
    await client.activate("user/id");
    await client.assignRole("user/id", "role-id");
    await client.assignScope("user/id", "scope-id");
    await client.removeRole("user/id", "role-id");
    await client.removeScope("user/id", "scope-id");
    await client.revokeSessions("user/id");

    expect(request).toHaveBeenCalledTimes(9);
    for (const [call] of request.mock.calls) {
      expect(call).toEqual(expect.objectContaining({ retryMode: "none" }));
    }
    expect(request.mock.calls[1]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("updateUser", {
          path: { userId: "user/id" },
        }),
        method: "PATCH",
      }),
    );
    expect(request.mock.calls[2]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("disable", {
          path: { userId: "user/id" },
        }),
        body: JSON.stringify({ reason: "security review" }),
      }),
    );
    expect(request.mock.calls[3]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("activateUser", {
          path: { id: "user/id" },
        }),
        method: "POST",
      }),
    );
  });

  it("requires matching company scope and explicit confirmation", () => {
    const confirm = vi.fn(() => true);
    expect(
      requireUserMutationConfirmation(
        {
          action: "assign-role",
          userId: "user",
          targetCompanyId: "other-company",
          currentCompanyId: "company",
          reason: null,
        },
        confirm,
      ),
    ).toBe(false);
    expect(confirm).not.toHaveBeenCalled();
    expect(
      requireUserMutationConfirmation(
        {
          action: "disable",
          userId: "user",
          targetCompanyId: "company",
          currentCompanyId: "company",
          reason: "  review  ",
        },
        confirm,
      ),
    ).toBe(true);
    expect(confirm).toHaveBeenCalledWith(
      expect.objectContaining({ reason: "review" }),
    );
  });

  it("records invitation and effective-access boundaries", () => {
    expect(usersMutationPolicy).toEqual({
      automaticRetry: false,
      duplicateSubmission: "disable-while-pending",
      conflict: "reload-latest-and-require-explicit-reapply",
      authorization: "backend-final",
      audit: "backend-authoritative",
      invitation: "unsupported-no-contract",
      effectiveAccessPreview: "implemented-server-projection",
      selfDisable: "blocked-by-ui-and-backend",
      lastCriticalAdminRemoval: "blocked-until-backend-assurance",
    });
  });

  it("blocks self-lockout and fails closed without critical-admin assurance", () => {
    expect(
      criticalAccessDecision({
        action: "disable",
        actorUserId: "admin",
        targetUserId: "admin",
        backendConfirmsCriticalAdminRemains: null,
      }),
    ).toEqual({ allowed: false, warning: "self-lockout" });
    expect(
      criticalAccessDecision({
        action: "remove-role",
        actorUserId: "admin",
        targetUserId: "other",
        backendConfirmsCriticalAdminRemains: null,
      }),
    ).toEqual({
      allowed: false,
      warning: "critical-admin-assurance-required",
    });
    expect(
      criticalAccessDecision({
        action: "remove-role",
        actorUserId: "admin",
        targetUserId: "other",
        backendConfirmsCriticalAdminRemains: true,
      }),
    ).toEqual({
      allowed: true,
      warning: "high-risk-confirmation-required",
    });
  });

  it("invalidates access projections and refreshes only the current session", async () => {
    const invalidateQueries = vi.fn(() => Promise.resolve());
    const refreshCurrentSession = vi.fn(() => Promise.resolve());
    expect(
      await reconcileAfterUserAccessChange(
        { invalidateQueries } as never,
        scope,
        {
          currentUserId: "current",
          affectedUserId: "current",
          refreshCurrentSession,
        },
      ),
    ).toBe("current-session-refreshed");
    expect(invalidateQueries).toHaveBeenCalledTimes(3);
    expect(refreshCurrentSession).toHaveBeenCalledOnce();

    expect(
      await reconcileAfterUserAccessChange(
        { invalidateQueries } as never,
        scope,
        {
          currentUserId: "current",
          affectedUserId: "other",
          refreshCurrentSession,
        },
      ),
    ).toBe("affected-session-revocation-required");
    expect(refreshCurrentSession).toHaveBeenCalledOnce();
  });

  it("keeps technical roles from implying HR or finance permissions", () => {
    expect(isTechnicalRoleCode("system.admin")).toBe(true);
    expect(
      technicalRoleWouldImplyUnrelatedHrFinance("system.admin", [
        "security.user.manage",
      ]),
    ).toBe(false);
    expect(
      technicalRoleWouldImplyUnrelatedHrFinance("system.admin", [
        "hr.employee.manage",
      ]),
    ).toBe(true);
  });
});
