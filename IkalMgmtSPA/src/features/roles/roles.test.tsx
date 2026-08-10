import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { RolesPage } from "./RolesPage";
import {
  adaptPermissionCatalogueItem,
  adaptRoleListItem,
  groupPermissions,
  isApprovedHighRiskPermission,
  permissionsQueryKey,
  rolesAccess,
  rolesDisplayPolicy,
  rolesPrivacyPolicy,
  rolesQueryKey,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Roles foundation", () => {
  it("adapts backend role and permission projections", () => {
    expect(
      adaptRoleListItem({
        id,
        ikalCompanyId: id,
        code: "ops.manager",
        nameEn: "Operations Manager",
        nameAr: "مدير العمليات",
        status: "ACTIVE",
      }),
    ).toEqual({
      id,
      companyId: id,
      code: "ops.manager",
      name: { en: "Operations Manager", ar: "مدير العمليات" },
      status: "ACTIVE",
    });
    expect(
      adaptPermissionCatalogueItem({
        id,
        code: "security.user.read",
        domain: "security",
        resource: "user",
        action: "read",
        descriptionEn: "Read users",
        descriptionAr: "قراءة المستخدمين",
      }),
    ).toMatchObject({
      id,
      code: "security.user.read",
      domain: "security",
      resource: "user",
      action: "read",
    });
  });

  it("keeps role read/manage and permission-catalogue guards independent", () => {
    expect(
      rolesAccess(new Set(["security.role.read", "security.permission.read"])),
    ).toEqual({
      mayRead: true,
      mayManage: false,
      mayReadPermissionCatalogue: true,
    });
  });

  it("groups the permission catalogue deterministically by domain/resource/action", () => {
    const permission = (
      code: string,
      domain: string,
      resource: string,
      action: string,
    ) =>
      adaptPermissionCatalogueItem({
        id,
        code,
        domain,
        resource,
        action,
        descriptionEn: code,
        descriptionAr: null,
      });
    expect(
      groupPermissions([
        permission("menu.item.write", "menu", "item", "write"),
        permission("security.user.read", "security", "user", "read"),
        permission("menu.item.read", "menu", "item", "read"),
      ]),
    ).toEqual([
      {
        domain: "menu",
        resources: [
          {
            resource: "item",
            permissions: [
              expect.objectContaining({ action: "read" }),
              expect.objectContaining({ action: "write" }),
            ],
          },
        ],
      },
      {
        domain: "security",
        resources: [
          {
            resource: "user",
            permissions: [expect.objectContaining({ action: "read" })],
          },
        ],
      },
    ]);
  });

  it("highlights only codes in the approved high-risk catalogue", () => {
    expect(isApprovedHighRiskPermission("security.role.manage")).toBe(true);
    expect(isApprovedHighRiskPermission("security.user.read")).toBe(false);
    expect(isApprovedHighRiskPermission("invented.super.admin")).toBe(false);
  });

  it("keys role and permission reads by every scope dimension", () => {
    expect(rolesQueryKey(scope)).toEqual([
      "security",
      "roles",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
    expect(permissionsQueryKey(scope)).toEqual([
      "security",
      "permissions",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });

  it("defines fail-closed cache and fixture privacy", () => {
    expect(rolesPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      payloadsAllowedInUrlsLogsOrAnalytics: false,
      screenshotsMayContainRealAccessData: false,
      realAssignmentsInFixtures: false,
      clearOnLogoutOrScopeChange: true,
    });
    expect(rolesDisplayPolicy).toEqual({
      directionSource: "locale-and-backend-meta",
      bidiIsolation: true,
      timeZone: "Asia/Riyadh",
      instantSource: "backend-only",
      currency: "not-applicable-no-money-field",
    });
  });

  it("renders bilingual metadata and safe denial", () => {
    const { rerender } = render(<RolesPage locale="en" scope={scope} />);
    expect(screen.getByRole("heading", { name: "Roles" })).toBeVisible();
    rerender(
      <RolesPage
        locale="en"
        scope={scope}
        state={{ kind: "permission-limited" }}
      />,
    );
    expect(screen.getByRole("status")).toHaveTextContent(
      "Role access is unavailable",
    );
    rerender(<RolesPage locale="ar" scope={scope} />);
    expect(screen.getByRole("heading", { name: "الأدوار" })).toBeVisible();
  });

  it.each([
    ["loading", "Loading roles", "status", "true"],
    ["empty", "No roles", "status", null],
    ["filtered-empty", "No matching roles", "status", null],
    ["permission-limited", "Role access is unavailable", "status", null],
    ["validation", "Role validation failed", "alert", null],
    ["conflict", "Role changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Role service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Role management is unavailable", "status", null],
    ["submitting", "Saving role", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state accessibly", (kind, text, role, busy) => {
    render(<RolesPage locale="en" scope={scope} state={{ kind }} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });

  it("renders bilingual role data with bidi-safe code", () => {
    const role = adaptRoleListItem({
      id,
      ikalCompanyId: id,
      code: "ops.manager/2026",
      nameEn: "Operations Manager",
      nameAr: "مدير العمليات",
      status: "ACTIVE",
    });
    const { container } = render(
      <RolesPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", roles: [role] }}
      />,
    );
    expect(screen.getByText("مدير العمليات")).toBeVisible();
    expect(screen.getByText("ops.manager/2026").tagName).toBe("BDI");
    expect(screen.getByText(id).tagName).toBe("BDI");
    expect(container.querySelector(".roles-layout")).not.toBeNull();
    expect(container.querySelector("button")).toBeNull();
  });
});
