import { render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";

const actorId = "00000000-0000-4000-8000-000000000010";
const userId = "00000000-0000-4000-8000-000000000020";
const companyId = "00000000-0000-4000-8000-000000000030";
const accessScopeId = "00000000-0000-4000-8000-000000000040";
const targetId = "00000000-0000-4000-8000-000000000050";

const mocks = vi.hoisted(() => ({
  assign: vi.fn(() => Promise.resolve()),
  remove: vi.fn(() => Promise.resolve()),
  loadEffectiveAccess: vi.fn(),
  notifyAccessChanged: vi.fn(),
}));

vi.mock("./api", () => ({
  assignScopeToUser: mocks.assign,
  removeScopeFromUser: mocks.remove,
  loadScopeDetail: vi.fn(),
  loadScopes: vi.fn(),
}));

vi.mock("@features/users/api", () => ({
  loadEffectiveAccess: mocks.loadEffectiveAccess,
  loadUsers: vi.fn(),
}));

vi.mock("@shared/auth/access-events", () => ({
  notifyAccessChanged: mocks.notifyAccessChanged,
}));

vi.mock("@shared/api/use-backend-resource", () => ({
  useBackendResource: (key: string) =>
    key.includes("scope-users")
      ? {
          kind: "success",
          value: [
            {
              id: userId,
              companyId,
              displayName: "Scope Operator",
              maskedEmail: null,
              maskedPhone: null,
              userType: "INTERNAL",
              status: "ACTIVE",
              mfaEnabled: false,
              lastLoginAt: null,
              accountLocked: false,
              activeSessionCount: 0,
              roleCodes: [],
              assignedScopes: [],
              technicalRole: false,
            },
          ],
        }
      : {
          kind: "success",
          value: [
            {
              accessScopeId,
              companyId,
              scopeType: "OUTLET",
              targetId,
              name: { en: "Abha Outlet", ar: "منفذ أبها" },
            },
          ],
        },
}));

import { Permission } from "@shared/permissions/permission-catalogue";
import { ScopesRuntimePage } from "./ScopesRuntimePage";

describe("Permission Scopes runtime assignment", () => {
  it("shows the assigned exact scope and does not refresh the actor session for another user", async () => {
    mocks.loadEffectiveAccess
      .mockResolvedValueOnce({
        userId,
        ikalCompanyId: companyId,
        effectivePermissions: [],
        resolvedScopes: [],
      })
      .mockResolvedValueOnce({
        userId,
        ikalCompanyId: companyId,
        effectivePermissions: [],
        resolvedScopes: [{ type: "OUTLET", resourceId: targetId }],
      });
    const interaction = userEvent.setup();
    render(
      <ScopesRuntimePage
        locale="en"
        scope={{
          company: null,
          legalEntity: null,
          brand: null,
          outlet: null,
          kitchen: null,
        }}
        session={{
          userId: actorId,
          ikalCompanyId: companyId,
          userType: "INTERNAL",
          status: "ACTIVE",
          mfaEnabled: false,
          effectivePermissions: [
            Permission.SecurityScopeManage,
            Permission.SecurityUserRead,
          ],
          resolvedScopes: [],
        }}
      />,
    );

    await interaction.selectOptions(
      screen.getByRole("combobox", { name: "User" }),
      userId,
    );
    await waitFor(() => {
      expect(mocks.loadEffectiveAccess).toHaveBeenCalledWith("en", userId);
    });
    await interaction.click(
      screen.getByRole("button", { name: "Assign exact scope" }),
    );
    const confirmation = screen.getByRole("dialog", {
      name: "Assign exact scope",
    });
    await interaction.click(
      within(confirmation).getByRole("button", { name: "Assign scope" }),
    );

    await waitFor(() => {
      expect(
        screen.getByRole("button", { name: "Remove exact scope" }),
      ).toBeVisible();
    });
    expect(mocks.assign).toHaveBeenCalledWith("en", userId, accessScopeId);
    expect(mocks.notifyAccessChanged).not.toHaveBeenCalled();
  });
});
