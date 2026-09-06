import {
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { UsersPage } from "./UsersPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptUserDirectoryRow,
  activeUserDirectoryFilterCount,
  defaultUserDirectoryFilters,
  filterUserDirectory,
  adaptUserSession,
  usersAccess,
  usersDisplayPolicy,
  usersDirectoryContract,
  usersPrivacyPolicy,
  usersQueryKey,
} from "./model";
import {
  requestConfirmation,
  requestTextInput,
} from "@shared/ui/confirmation-flow";

vi.mock("@shared/ui/confirmation-flow", () => ({
  requestConfirmation: vi.fn(),
  requestTextInput: vi.fn(),
}));

const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

afterEach(() => {
  vi.clearAllMocks();
});

describe("Users foundation", () => {
  it("explains identity-provider provisioning and marks the credential temporary", () => {
    render(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "empty" }}
        canManage
      />,
    );

    const createToggle = screen.getByRole("button", {
      name: "Create new user",
    });
    expect(createToggle).toHaveAttribute("aria-expanded", "false");
    expect(
      screen.queryByRole("form", { name: "Create internal user" }),
    ).not.toBeInTheDocument();
    fireEvent.click(createToggle);
    expect(createToggle).toHaveAttribute("aria-expanded", "true");
    expect(
      screen.getByText(
        /Creates the sign-in identity in the identity provider/u,
      ),
    ).toBeVisible();
    expect(screen.getByPlaceholderText("Temporary password")).toHaveAttribute(
      "autocomplete",
      "new-password",
    );
    expect(
      screen.queryByRole("heading", { name: "Activation status" }),
    ).not.toBeInTheDocument();
    expect(
      screen.getByRole("form", { name: "Create internal user" }),
    ).toHaveClass("users-create-card");
    fireEvent.click(createToggle);
    expect(createToggle).toHaveAttribute("aria-expanded", "false");
    expect(
      screen.queryByRole("form", { name: "Create internal user" }),
    ).not.toBeInTheDocument();
  });

  it("expands the Material filter card and filters the directory by multiple criteria", () => {
    const administrator = adaptUserDirectoryRow({
      id,
      ikalCompanyId: id,
      maskedEmail: "a***@ikal.test",
      displayName: "Test Administrator",
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: true,
      accountLocked: false,
      activeSessionCount: 2,
      roleCodes: ["system.admin"],
    });
    const employee = adaptUserDirectoryRow({
      id: "00000000-0000-4000-8000-000000000002",
      ikalCompanyId: id,
      maskedEmail: "e***@ikal.test",
      displayName: "Disabled Employee",
      userType: "EMPLOYEE",
      status: "DISABLED",
      mfaEnabled: false,
      accountLocked: true,
      activeSessionCount: 0,
      roleCodes: ["employee"],
    });
    render(
      <UsersPage
        canManage
        locale="en"
        scope={scope}
        state={{ kind: "success", users: [administrator, employee] }}
      />,
    );

    const filterToggle = screen.getByRole("button", { name: "Filter users" });
    const createToggle = screen.getByRole("button", {
      name: "Create new user",
    });
    expect(
      filterToggle.querySelector(".users-filter-toggle__icon svg"),
    ).toBeInTheDocument();
    expect(
      filterToggle.querySelector(".users-filter-toggle__chevron svg"),
    ).toBeInTheDocument();
    expect(filterToggle).toHaveAttribute("aria-expanded", "false");
    fireEvent.click(filterToggle);
    expect(filterToggle).toHaveAttribute("aria-expanded", "true");
    const filterCard = screen.getByRole("form", { name: "Filter users" });
    expect(filterCard).toHaveClass("users-filter-card");

    fireEvent.change(within(filterCard).getByLabelText("User type"), {
      target: { value: "EMPLOYEE" },
    });
    fireEvent.change(within(filterCard).getByLabelText("Status"), {
      target: { value: "DISABLED" },
    });
    fireEvent.change(within(filterCard).getByLabelText("Sessions"), {
      target: { value: "NONE" },
    });
    fireEvent.click(
      within(filterCard).getByRole("button", { name: "Apply filters" }),
    );

    expect(screen.queryByText("Test Administrator")).not.toBeInTheDocument();
    expect(screen.getByText("Disabled Employee")).toBeVisible();
    expect(filterToggle).toHaveTextContent("3");
    fireEvent.click(within(filterCard).getByRole("button", { name: "Reset" }));
    expect(screen.getByText("Test Administrator")).toBeVisible();
    expect(screen.getByText("Disabled Employee")).toBeVisible();

    fireEvent.click(createToggle);
    expect(filterToggle).toHaveAttribute("aria-expanded", "false");
    expect(createToggle).toHaveAttribute("aria-expanded", "true");

    expect(activeUserDirectoryFilterCount(defaultUserDirectoryFilters)).toBe(0);
    expect(
      filterUserDirectory(
        [administrator, employee],
        { ...defaultUserDirectoryFilters, account: "LOCKED" },
        "en",
      ),
    ).toEqual([employee]);
  });

  it("adapts the backend projection without identity records or raw contacts", () => {
    const user = adaptUserDirectoryRow({
      id,
      ikalCompanyId: id,
      email: "admin@example.test",
      phone: "+966500001234",
      displayName: "Test Admin",
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: true,
      identities: [{ id, provider: "PASSWORD", email: "secret@example.test" }],
    });
    expect(user).toEqual({
      id,
      companyId: id,
      displayName: "Test Admin",
      maskedEmail: "a***@example.test",
      maskedPhone: "***1234",
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: true,
      lastLoginAt: null,
      accountLocked: false,
      activeSessionCount: 0,
      roleCodes: [],
      assignedScopes: [],
      technicalRole: false,
    });
    expect(user).not.toHaveProperty("identities");
    expect(JSON.stringify(user)).not.toContain("admin@example.test");
  });

  it("accepts deterministic backend UUIDs for tenants and assigned scopes", () => {
    const deterministicUserId = "9ae6285e-7885-2463-d698-5741e6a8dc99";
    const deterministicCompanyId = "00000000-0000-0000-0000-000000000001";
    const deterministicScopeId = "767fbd60-d360-8400-d2c0-a94757bee254";
    const deterministicResourceId = "45f92290-a928-40a2-d543-1fda29ce03d3";

    expect(
      adaptUserDirectoryRow({
        id: deterministicUserId,
        ikalCompanyId: deterministicCompanyId,
        displayName: "Seeded User",
        userType: "INTERNAL",
        status: "ACTIVE",
        mfaEnabled: false,
        assignedScopes: [
          {
            id: deterministicScopeId,
            type: "LEGAL_ENTITY",
            resourceId: deterministicResourceId,
          },
        ],
      }),
    ).toEqual(
      expect.objectContaining({
        id: deterministicUserId,
        companyId: deterministicCompanyId,
        assignedScopes: [
          {
            id: deterministicScopeId,
            type: "LEGAL_ENTITY",
            resourceId: deterministicResourceId,
          },
        ],
      }),
    );
  });

  it("adapts session list without secrets", () => {
    expect(
      adaptUserSession({
        id,
        issuedAt: "2026-01-01T00:00:00Z",
        expiresAt: "2026-01-01T01:00:00Z",
        lastUsedAt: null,
        active: true,
      }),
    ).toEqual({
      id,
      issuedAt: "2026-01-01T00:00:00Z",
      expiresAt: "2026-01-01T01:00:00Z",
      lastUsedAt: null,
      active: true,
    });
    expect(() =>
      adaptUserSession({
        id,
        issuedAt: "2026-01-01T00:00:00Z",
        expiresAt: "2026-01-01T01:00:00Z",
        active: true,
        tokenHash: "secret",
      }),
    ).toThrow(/secrets/);
  });

  it("keeps route and action permissions independent", () => {
    expect(
      usersAccess(
        new Set([Permission.SecurityUserRead, Permission.SecurityScopeManage]),
      ),
    ).toEqual({
      mayRead: true,
      mayManage: false,
      mayManageScopes: true,
    });
  });

  it("keys reads by all scope dimensions", () => {
    expect(usersQueryKey(scope)).toEqual([
      "security",
      "users",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });

  it("defines sensitive-cache and contact privacy rules", () => {
    expect(usersPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      rawContactsInViewModel: false,
      identityRecordsInViewModel: false,
      payloadsAllowedInUrlsLogsOrAnalytics: false,
      screenshotsOrFixturesMayContainRealData: false,
      clearOnLogoutOrScopeChange: true,
    });
    expect(usersDisplayPolicy).toEqual({
      directionSource: "locale-and-backend-meta",
      bidiIsolation: true,
      timeZone: "Asia/Riyadh",
      instantSource: "backend-only",
      currency: "not-applicable-no-money-field",
    });
    expect(usersDirectoryContract).toEqual({
      maskedContact: "server-masked-or-frontend-derived",
      userType: true,
      status: true,
      mfa: true,
      roles: true,
      scopes: true,
      lastLogin: true,
      accountLocked: true,
      activeSessionCount: true,
      clientFilters: true,
      serverSearch: false,
      serverFilters: false,
    });
  });

  it.each([
    ["loading", "Loading users", "status", "true"],
    ["empty", "No users", "status", null],
    ["filtered-empty", "No matching users", "status", null],
    ["permission-limited", "User access is unavailable", "status", null],
    ["validation", "User validation failed", "alert", null],
    ["conflict", "User changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "User service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "User management is unavailable", "status", null],
    ["submitting", "Saving user", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state accessibly", (kind, text, role, busy) => {
    render(<UsersPage locale="en" scope={scope} state={{ kind }} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });

  it("renders equivalent bilingual rows with bidi-safe values", () => {
    const user = adaptUserDirectoryRow({
      id,
      ikalCompanyId: id,
      email: "admin@example.test",
      phone: null,
      displayName: "مدير Test",
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: true,
      identities: [],
    });
    const { container } = render(
      <UsersPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", users: [user] }}
      />,
    );
    expect(screen.getByText("مدير Test")).toBeVisible();
    expect(screen.getByText("a***@example.test").tagName).toBe("BDI");
    expect(screen.getByText(id).tagName).toBe("BDI");
    expect(container.querySelector(".users-layout")).not.toBeNull();
    expect(
      screen.getByRole("button", { name: "تصفية المستخدمين" }),
    ).toBeVisible();
  });

  it("renders bilingual metadata and safe denied/not-found states", () => {
    const { rerender } = render(<UsersPage locale="en" scope={scope} />);
    expect(screen.getByRole("heading", { name: "Users" })).toBeVisible();
    rerender(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "permission-limited" }}
      />,
    );
    expect(screen.getByRole("status")).toHaveTextContent(
      "User access is unavailable",
    );
    rerender(
      <UsersPage locale="ar" scope={scope} state={{ kind: "not-found" }} />,
    );
    expect(screen.getByRole("heading", { name: "المستخدمون" })).toBeVisible();
    expect(screen.getByRole("alert")).toHaveTextContent("الصفحة غير متاحة");
  });

  it("renders session and account indicators with a technical-role warning", () => {
    const user = adaptUserDirectoryRow({
      id,
      ikalCompanyId: id,
      maskedEmail: "a***@example.invalid",
      displayName: "System Admin",
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: true,
      lastLoginAt: "2026-01-01T00:00:00Z",
      accountLocked: false,
      activeSessionCount: 2,
      roleCodes: ["system.admin"],
      assignedScopes: [{ id, type: "IKAL_COMPANY", resourceId: id }],
    });
    render(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "success", users: [user] }}
        detail={user}
        inspector={{
          view: "detail",
          userId: user.id,
          userLabel: user.displayName,
          status: "success",
        }}
        canManage
        currentUserId="00000000-0000-4000-8000-000000000099"
        roleCatalogue={[
          {
            id,
            companyId: id,
            code: "system.admin",
            name: { en: "System administrator", ar: "مسؤول النظام" },
            status: "ACTIVE",
          },
        ]}
        scopeCatalogue={[
          {
            accessScopeId: id,
            companyId: id,
            scopeType: "IKAL_COMPANY",
            targetId: id,
            name: { en: "Ikal headquarters", ar: "المقر الرئيسي لإيكال" },
          },
        ]}
      />,
    );
    expect(screen.getAllByText("Last login").length).toBeGreaterThan(0);
    expect(screen.getByText("Unlocked")).toBeVisible();
    expect(screen.getAllByText("2").length).toBeGreaterThan(0);
    const dialog = screen.getByRole("dialog", {
      name: "User detail: System Admin",
    });
    expect(dialog).toHaveClass("user-dialog", "user-inspector");
    expect(within(dialog).queryByText(id)).not.toBeInTheDocument();
    expect(within(dialog).getByText(/System administrator/u)).toBeVisible();
    expect(within(dialog).getByText(/Ikal headquarters/u)).toBeVisible();
    expect(
      screen.getAllByText(
        /Technical role: does not grant HR, payroll, or finance access/u,
      ).length,
    ).toBeGreaterThan(0);
    expect(screen.getByRole("button", { name: "Disable" })).toBeEnabled();
  });

  it("blocks self-disable and shows effective-access preview", () => {
    const user = adaptUserDirectoryRow({
      id,
      ikalCompanyId: id,
      email: "self@example.invalid",
      displayName: "Self",
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: false,
    });
    render(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "success", users: [user] }}
        canManage
        currentUserId={id}
        access={{
          userId: id,
          ikalCompanyId: id,
          effectivePermissions: ["security.user.read"],
          resolvedScopes: [{ type: "IKAL_COMPANY", resourceId: id }],
        }}
        inspector={{
          view: "access",
          userId: id,
          userLabel: "User",
          status: "success",
        }}
        scopeCatalogue={[
          {
            accessScopeId: id,
            companyId: id,
            scopeType: "IKAL_COMPANY",
            targetId: id,
            name: { en: "Company-wide access", ar: "وصول على مستوى الشركة" },
          },
        ]}
      />,
    );
    expect(screen.getByRole("button", { name: "Disable" })).toBeDisabled();
    expect(
      screen.getByRole("heading", { name: "Effective access" }),
    ).toBeVisible();
    expect(screen.getByText("security.user.read")).toBeVisible();
    const accessDialog = screen.getByRole("dialog", {
      name: "Effective access: User",
    });
    expect(
      within(accessDialog).getByText(/Company-wide access/u),
    ).toBeVisible();
    expect(within(accessDialog).queryByText(id)).not.toBeInTheDocument();
    expect(JSON.stringify(user)).not.toContain("self@example.invalid");
  });

  it("wires detail, effective-access, and session buttons to the selected user", () => {
    const user = adaptUserDirectoryRow({
      id,
      ikalCompanyId: id,
      maskedEmail: "u***@example.invalid",
      displayName: "Selected User",
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: true,
    });
    const onOpenDetail = vi.fn();
    const onPreview = vi.fn();
    const onListSessions = vi.fn();
    render(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "success", users: [user] }}
        canManage
        currentUserId="00000000-0000-4000-8000-000000000099"
        onOpenDetail={onOpenDetail}
        onPreview={onPreview}
        onListSessions={onListSessions}
      />,
    );

    fireEvent.click(screen.getByRole("button", { name: "Detail" }));
    fireEvent.click(screen.getByRole("button", { name: "Effective access" }));
    fireEvent.click(screen.getByRole("button", { name: "Sessions" }));

    expect(onOpenDetail).toHaveBeenCalledWith(id, "Selected User");
    expect(onPreview).toHaveBeenCalledWith(id, "Selected User");
    expect(onListSessions).toHaveBeenCalledWith(id, "Selected User");
  });

  it("shows immediate progress, actionable failure, retry, and close states", () => {
    const onClose = vi.fn();
    const onRetry = vi.fn();
    const { rerender } = render(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "empty" }}
        inspector={{
          view: "detail",
          userId: id,
          userLabel: "Selected User",
          status: "loading",
        }}
        onCloseInspector={onClose}
      />,
    );

    const loadingDialog = screen.getByRole("dialog", {
      name: "User detail: Selected User",
    });
    expect(loadingDialog).toBeVisible();
    expect(within(loadingDialog).getByRole("status")).toHaveTextContent(
      "Loading data",
    );
    fireEvent.click(screen.getByRole("button", { name: "Close" }));
    expect(onClose).toHaveBeenCalledOnce();

    rerender(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "empty" }}
        inspector={{
          view: "access",
          userId: id,
          userLabel: "Selected User",
          status: "error",
        }}
        onCloseInspector={onClose}
        onRetryInspector={onRetry}
      />,
    );
    expect(screen.getByRole("alert")).toHaveTextContent(
      "This information could not be loaded",
    );
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    expect(onRetry).toHaveBeenCalledOnce();
  });

  it("renders an explicit empty result when a user has no active sessions", () => {
    render(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "empty" }}
        sessions={[]}
        inspector={{
          view: "sessions",
          userId: id,
          userLabel: "Selected User",
          status: "success",
        }}
      />,
    );

    const sessionsDialog = screen.getByRole("dialog", {
      name: "Active sessions: Selected User",
    });
    expect(sessionsDialog).toBeVisible();
    expect(within(sessionsDialog).getByRole("status")).toHaveTextContent(
      "No active sessions",
    );
  });

  it("wires every managed account, role, scope, and session action", async () => {
    const assignedRoleId = "00000000-0000-4000-8000-000000000002";
    const availableRoleId = "00000000-0000-4000-8000-000000000003";
    const assignedScopeId = "00000000-0000-4000-8000-000000000004";
    const availableScopeId = "00000000-0000-4000-8000-000000000005";
    const assignedResourceId = "00000000-0000-4000-8000-000000000006";
    const availableResourceId = "00000000-0000-4000-8000-000000000007";
    const activeUser = adaptUserDirectoryRow({
      id,
      ikalCompanyId: id,
      maskedEmail: "u***@example.invalid",
      displayName: "Managed User",
      userType: "INTERNAL",
      status: "ACTIVE",
      mfaEnabled: true,
      roleCodes: ["role.assigned"],
      assignedScopes: [
        {
          id: assignedScopeId,
          type: "OUTLET",
          resourceId: assignedResourceId,
        },
      ],
    });
    const callbacks = {
      update: vi.fn(),
      disable: vi.fn(),
      activate: vi.fn(),
      assignRole: vi.fn(),
      removeRole: vi.fn(),
      assignScope: vi.fn(),
      removeScope: vi.fn(),
      revoke: vi.fn(),
    };
    vi.mocked(requestConfirmation).mockImplementation(async (request) => {
      if (typeof request !== "string" && request.execute) {
        await request.execute("security review");
      }
      return true;
    });
    vi.mocked(requestTextInput).mockResolvedValueOnce("Updated User");

    const { rerender } = render(
      <UsersPage
        locale="en"
        scope={scope}
        state={{ kind: "success", users: [activeUser] }}
        canManage
        canManageScopes
        currentUserId="00000000-0000-4000-8000-000000000099"
        roleCatalogue={[
          {
            id: assignedRoleId,
            companyId: id,
            code: "role.assigned",
            name: { en: "Assigned role", ar: "الدور المعين" },
            status: "ACTIVE",
          },
          {
            id: availableRoleId,
            companyId: id,
            code: "role.available",
            name: { en: "Available role", ar: "الدور المتاح" },
            status: "ACTIVE",
          },
        ]}
        scopeCatalogue={[
          {
            accessScopeId: assignedScopeId,
            companyId: id,
            scopeType: "OUTLET",
            targetId: assignedResourceId,
            name: { en: "Assigned outlet", ar: "المنفذ المعين" },
          },
          {
            accessScopeId: availableScopeId,
            companyId: id,
            scopeType: "OUTLET",
            targetId: availableResourceId,
            name: { en: "Available outlet", ar: "المنفذ المتاح" },
          },
        ]}
        onUpdate={callbacks.update}
        onDisable={callbacks.disable}
        onActivate={callbacks.activate}
        onAssignRole={callbacks.assignRole}
        onRemoveRole={callbacks.removeRole}
        onAssignScope={callbacks.assignScope}
        onRemoveScope={callbacks.removeScope}
        onRevoke={callbacks.revoke}
      />,
    );

    fireEvent.click(screen.getByRole("button", { name: "Update" }));
    await waitFor(() => {
      expect(callbacks.update).toHaveBeenCalledWith(id, "Updated User");
    });
    fireEvent.click(screen.getByRole("button", { name: "Disable" }));
    await waitFor(() => {
      expect(callbacks.disable).toHaveBeenCalledWith(id, "security review");
    });
    fireEvent.click(screen.getByRole("button", { name: "Assign role" }));
    let actionDialog = screen.getByRole("dialog", {
      name: "Assign role: Managed User",
    });
    expect(within(actionDialog).queryByText(availableRoleId)).toBeNull();
    fireEvent.click(
      within(actionDialog).getByRole("button", { name: "Close" }),
    );
    expect(
      screen.queryByRole("dialog", { name: "Assign role: Managed User" }),
    ).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Assign role" }));
    actionDialog = screen.getByRole("dialog", {
      name: "Assign role: Managed User",
    });
    const availableRoleOption = within(actionDialog).getByRole("radio", {
      name: /Available role · role\.available/u,
    });
    expect(availableRoleOption).toHaveClass("user-selection-option__input");
    expect(availableRoleOption.closest("label")).toHaveAttribute(
      "data-selected",
      "false",
    );
    expect(
      availableRoleOption.parentElement?.querySelector(
        ".user-selection-option__control",
      ),
    ).toBeInTheDocument();
    fireEvent.click(availableRoleOption);
    expect(availableRoleOption.closest("label")).toHaveAttribute(
      "data-selected",
      "true",
    );
    fireEvent.click(
      within(actionDialog).getByRole("button", { name: "Assign role" }),
    );
    expect(callbacks.assignRole).toHaveBeenCalledWith(id, availableRoleId);
    fireEvent.click(screen.getByRole("button", { name: "Remove role" }));
    actionDialog = screen.getByRole("dialog", {
      name: "Remove role: Managed User",
    });
    fireEvent.click(
      within(actionDialog).getByRole("radio", {
        name: /Assigned role · role\.assigned/u,
      }),
    );
    fireEvent.click(
      within(actionDialog).getByRole("button", { name: "Remove role" }),
    );
    expect(callbacks.removeRole).toHaveBeenCalledWith(id, assignedRoleId);
    fireEvent.click(screen.getByRole("button", { name: "Assign scope" }));
    actionDialog = screen.getByRole("dialog", {
      name: "Assign scope: Managed User",
    });
    fireEvent.click(
      within(actionDialog).getByRole("radio", {
        name: /Available outlet · Outlet/u,
      }),
    );
    fireEvent.click(
      within(actionDialog).getByRole("button", { name: "Assign scope" }),
    );
    expect(callbacks.assignScope).toHaveBeenCalledWith(id, availableScopeId);
    fireEvent.click(screen.getByRole("button", { name: "Remove scope" }));
    actionDialog = screen.getByRole("dialog", {
      name: "Remove scope: Managed User",
    });
    fireEvent.click(
      within(actionDialog).getByRole("radio", {
        name: /Assigned outlet · Outlet/u,
      }),
    );
    fireEvent.click(
      within(actionDialog).getByRole("button", { name: "Remove scope" }),
    );
    expect(callbacks.removeScope).toHaveBeenCalledWith(id, assignedScopeId);
    fireEvent.click(screen.getByRole("button", { name: "Revoke sessions" }));
    await waitFor(() => {
      expect(callbacks.revoke).toHaveBeenCalledWith(id);
    });

    rerender(
      <UsersPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          users: [{ ...activeUser, status: "DISABLED" }],
        }}
        canManage
        currentUserId="00000000-0000-4000-8000-000000000099"
        onActivate={callbacks.activate}
      />,
    );
    fireEvent.click(screen.getByRole("button", { name: "Activate" }));
    await waitFor(() => {
      expect(callbacks.activate).toHaveBeenCalledWith(id);
    });
  });
});
