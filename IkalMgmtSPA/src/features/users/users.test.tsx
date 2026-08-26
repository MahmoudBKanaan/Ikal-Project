import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { UsersPage } from "./UsersPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptUserDirectoryRow,
  adaptUserSession,
  usersAccess,
  usersDisplayPolicy,
  usersDirectoryContract,
  usersPrivacyPolicy,
  usersQueryKey,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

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

    expect(
      screen.getByText(/Creates the sign-in identity in the identity provider/u),
    ).toBeVisible();
    expect(screen.getByPlaceholderText("Temporary password")).toHaveAttribute(
      "autocomplete",
      "new-password",
    );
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
    expect(container.querySelector("button")).toBeNull();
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
        canManage
        currentUserId="00000000-0000-4000-8000-000000000099"
      />,
    );
    expect(screen.getByText("Last login")).toBeVisible();
    expect(screen.getByText("Unlocked")).toBeVisible();
    expect(screen.getAllByText("2").length).toBeGreaterThan(0);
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
          effectivePermissions: ["security.user.read"],
          resolvedScopes: [{ type: "IKAL_COMPANY", resourceId: id }],
        }}
      />,
    );
    expect(screen.getByRole("button", { name: "Disable" })).toBeDisabled();
    expect(screen.getByText("Effective-access preview")).toBeVisible();
    expect(screen.getByText("security.user.read")).toBeVisible();
    expect(JSON.stringify(user)).not.toContain("self@example.invalid");
  });
});