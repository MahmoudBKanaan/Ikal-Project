import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { UsersPage } from "./UsersPage";
import {
  adaptUserDirectoryRow,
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
    });
    expect(user).not.toHaveProperty("identities");
    expect(JSON.stringify(user)).not.toContain("admin@example.test");
  });

  it("keeps route and action permissions independent", () => {
    expect(
      usersAccess(new Set(["security.user.read", "security.scope.manage"])),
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
      maskedContact: "frontend-derived-from-authorized-response",
      userType: true,
      status: true,
      mfa: true,
      roles: false,
      scopes: false,
      lastLogin: false,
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
});
