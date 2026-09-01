import {
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { UserDirectoryRow } from "./model";
import {
  loadEffectiveAccess,
  loadUser,
  loadUserSessions,
  loadUsers,
} from "./api";
import { UsersRuntimePage } from "./UsersRuntimePage";

vi.mock("./api", () => ({
  activateUser: vi.fn(),
  assignUserRole: vi.fn(),
  assignUserScope: vi.fn(),
  createInternalUser: vi.fn(),
  disableUser: vi.fn(),
  loadEffectiveAccess: vi.fn(),
  loadUser: vi.fn(),
  loadUserSessions: vi.fn(),
  loadUsers: vi.fn(),
  removeUserRole: vi.fn(),
  removeUserScope: vi.fn(),
  revokeUserSessions: vi.fn(),
  updateUser: vi.fn(),
}));
vi.mock("@features/roles/api", () => ({
  loadRoles: vi.fn(() => Promise.resolve([])),
}));
vi.mock("@features/scopes/api", () => ({
  loadScopes: vi.fn(() => Promise.resolve([])),
}));

const id = "00000000-0000-4000-8000-000000000001";
const otherId = "00000000-0000-4000-8000-000000000002";
const scope = {
  company: { id, label: "Company" },
  legalEntity: null,
  brand: null,
  outlet: null,
  kitchen: null,
} as const;
const user: UserDirectoryRow = {
  id: otherId,
  companyId: id,
  displayName: "Selected User",
  maskedEmail: "s***@example.invalid",
  maskedPhone: null,
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  lastLoginAt: null,
  accountLocked: false,
  activeSessionCount: 0,
  roleCodes: [],
  assignedScopes: [],
  technicalRole: false,
};
const session: CurrentUserSession = {
  userId: id,
  ikalCompanyId: id,
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  effectivePermissions: [
    Permission.SecurityUserRead,
    Permission.SecurityUserManage,
  ],
  resolvedScopes: [{ type: "IKAL_COMPANY", resourceId: id }],
};

afterEach(() => {
  vi.clearAllMocks();
});

describe("Users card runtime actions", () => {
  it("loads detail and shows an explicit empty session result", async () => {
    vi.mocked(loadUsers).mockResolvedValue([user]);
    vi.mocked(loadUser).mockResolvedValue(user);
    vi.mocked(loadUserSessions).mockResolvedValue([]);

    render(<UsersRuntimePage locale="en" scope={scope} session={session} />);

    fireEvent.click(await screen.findByRole("button", { name: "Detail" }));
    const detailDialog = await screen.findByRole("dialog", {
      name: "User detail: Selected User",
    });
    expect(
      await within(detailDialog).findByText("s***@example.invalid"),
    ).toBeVisible();
    expect(loadUser).toHaveBeenCalledWith("en", otherId);

    fireEvent.click(
      within(detailDialog).getByRole("button", { name: "Close" }),
    );
    expect(
      screen.queryByRole("dialog", { name: "User detail: Selected User" }),
    ).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Sessions" }));
    const sessionsDialog = await screen.findByRole("dialog", {
      name: "Active sessions: Selected User",
    });
    expect(
      await within(sessionsDialog).findByText("No active sessions"),
    ).toBeVisible();
    expect(loadUserSessions).toHaveBeenCalledWith("en", otherId);
  });

  it("surfaces an effective-access failure and retries the same user", async () => {
    vi.mocked(loadUsers).mockResolvedValue([user]);
    vi.mocked(loadEffectiveAccess)
      .mockRejectedValueOnce(new Error("unavailable"))
      .mockResolvedValueOnce({
        userId: otherId,
        ikalCompanyId: id,
        effectivePermissions: [Permission.SecurityUserRead],
        resolvedScopes: [{ type: "IKAL_COMPANY", resourceId: id }],
      });

    render(<UsersRuntimePage locale="en" scope={scope} session={session} />);

    fireEvent.click(
      await screen.findByRole("button", { name: "Effective access" }),
    );
    const accessDialog = await screen.findByRole("dialog", {
      name: "Effective access: Selected User",
    });
    expect(await within(accessDialog).findByRole("alert")).toHaveTextContent(
      "This information could not be loaded",
    );

    fireEvent.click(
      within(accessDialog).getByRole("button", { name: "Retry" }),
    );
    await waitFor(() => {
      expect(
        within(accessDialog).getByText(Permission.SecurityUserRead),
      ).toBeVisible();
    });
    expect(loadEffectiveAccess).toHaveBeenCalledTimes(2);
    expect(loadEffectiveAccess).toHaveBeenNthCalledWith(2, "en", otherId);
  });
});
