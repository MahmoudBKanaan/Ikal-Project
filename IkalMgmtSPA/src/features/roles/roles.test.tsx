import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import type { ReactElement } from "react";
import { describe, expect, it, vi } from "vitest";
import { RolesPage } from "./RolesPage";
import { RoleWorkspace } from "./RoleWorkspace";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptPermissionCatalogueItem,
  adaptRoleDetail,
  adaptRoleListItem,
  groupPermissions,
  isApprovedHighRiskPermission,
  permissionChangeWarning,
  permissionsQueryKey,
  roleAccessRefreshPolicy,
  rolesAccess,
  rolesDisplayPolicy,
  rolesPrivacyPolicy,
  rolesQueryKey,
} from "./model";

function renderRoles(ui: ReactElement) {
  return render(<MemoryRouter>{ui}</MemoryRouter>);
}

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
        code: Permission.SecurityUserRead,
        domain: "security",
        resource: "user",
        action: "read",
        descriptionEn: "Read users",
        descriptionAr: "قراءة المستخدمين",
      }),
    ).toMatchObject({
      id,
      code: Permission.SecurityUserRead,
      domain: "security",
      resource: "user",
      action: "read",
    });
  });

  it("accepts canonical PostgreSQL UUIDs used by deterministic role fixtures", () => {
    const companyId = "00000000-0000-0000-0000-000000000001";
    const versionEightRoleId = "eb1705ad-54b0-84d8-c876-2684d3ffd87b";

    expect(
      adaptRoleListItem({
        id: versionEightRoleId,
        ikalCompanyId: companyId,
        code: "dev.full.access",
        nameEn: "Dev Full Access",
        nameAr: "وصول كامل للتطوير",
        status: "ACTIVE",
      }),
    ).toMatchObject({ id: versionEightRoleId, companyId });
  });

  it("continues to reject malformed role identifiers", () => {
    expect(() =>
      adaptRoleListItem({
        id: "not-a-uuid",
        ikalCompanyId: "00000000-0000-0000-0000-000000000001",
        code: "invalid.role",
        nameEn: "Invalid role",
        nameAr: null,
        status: "ACTIVE",
      }),
    ).toThrow("Invalid id");
  });

  it("keeps role read/manage and permission-catalogue guards independent", () => {
    expect(
      rolesAccess(
        new Set([
          Permission.SecurityRoleRead,
          Permission.SecurityPermissionRead,
        ]),
      ),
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
        permission(Permission.SecurityUserRead, "security", "user", "read"),
        permission(Permission.MenuItemRead, "menu", "item", "read"),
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
    expect(isApprovedHighRiskPermission(Permission.SecurityRoleManage)).toBe(
      true,
    );
    expect(isApprovedHighRiskPermission(Permission.SecurityUserRead)).toBe(
      false,
    );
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

  it("keeps privilege warnings limited to the approved high-risk catalogue", () => {
    const permission = adaptPermissionCatalogueItem({
      id,
      code: Permission.SecurityRoleManage,
      domain: "security",
      resource: "role",
      action: "manage",
      descriptionEn: "Manage roles",
      descriptionAr: null,
    });
    expect(permissionChangeWarning(permission, "assign", "en")).toMatchObject({
      highRisk: true,
      title: "High-privilege permission warning",
    });
    expect(
      permissionChangeWarning(
        { ...permission, code: Permission.SecurityUserRead },
        "remove",
        "en",
      ),
    ).toMatchObject({ highRisk: false });
    expect(roleAccessRefreshPolicy).toEqual({
      invalidate: ["roles", "permissions", "users"],
      refreshCurrentSession: true,
      rebuildNavigationFromSession: true,
      affectedUsersImpact: "unknown-until-backend-projection",
    });
  });

  it("renders bilingual metadata and safe denial", () => {
    const { rerender } = renderRoles(<RolesPage locale="en" scope={scope} />);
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
    rerender(
      <MemoryRouter>
        <RolesPage locale="ar" scope={scope} />
      </MemoryRouter>,
    );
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
    renderRoles(<RolesPage locale="en" scope={scope} state={{ kind }} />);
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
    const { container } = renderRoles(
      <RolesPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", roles: [role] }}
      />,
    );
    expect(screen.getByText("مدير العمليات")).toBeVisible();
    expect(screen.getByText("ops.manager/2026").tagName).toBe("BDI");
    expect(screen.getByText(id).tagName).toBe("BDI");
    expect(
      screen.queryByRole("heading", { name: "حالة التفعيل" }),
    ).not.toBeInTheDocument();
    expect(container.querySelector(".roles-layout")).not.toBeNull();
    expect(container.querySelector("button")).toBeNull();
    expect(screen.getByRole("link", { name: "التفاصيل" })).toHaveAttribute(
      "href",
      `/security/roles/${id}`,
    );
  });

  it("exposes canonical activate and deactivate controls when management is allowed", () => {
    const role = adaptRoleListItem({
      id,
      ikalCompanyId: id,
      code: "ops.manager",
      nameEn: "Operations Manager",
      nameAr: "مدير العمليات",
      status: "ACTIVE",
    });
    const { rerender } = renderRoles(
      <RolesPage
        locale="en"
        scope={scope}
        state={{ kind: "success", roles: [role] }}
        mayManage
      />,
    );
    expect(screen.getByRole("button", { name: "Deactivate" })).toBeVisible();
    expect(screen.getByRole("link", { name: "Create role" })).toHaveAttribute(
      "href",
      "/security/roles/new",
    );
    rerender(
      <MemoryRouter>
        <RolesPage
          locale="en"
          scope={scope}
          state={{
            kind: "success",
            roles: [{ ...role, status: "INACTIVE" }],
          }}
          mayManage
        />
      </MemoryRouter>,
    );
    expect(screen.getByRole("button", { name: "Activate" })).toBeVisible();
  });

  it("renders the generated permission catalogue with high-privilege warnings", () => {
    const role = adaptRoleDetail({
      id,
      ikalCompanyId: id,
      code: "ops.manager",
      nameEn: "Operations Manager",
      nameAr: "مدير العمليات",
      status: "ACTIVE",
      permissions: [],
    });
    const permissions = [
      adaptPermissionCatalogueItem({
        id,
        code: Permission.SecurityRoleManage,
        domain: "security",
        resource: "role",
        action: "manage",
        descriptionEn: "Manage roles",
        descriptionAr: "إدارة الأدوار",
      }),
      adaptPermissionCatalogueItem({
        id: "00000000-0000-4000-8000-000000000002",
        code: Permission.SecurityUserRead,
        domain: "security",
        resource: "user",
        action: "read",
        descriptionEn: "Read users",
        descriptionAr: null,
      }),
    ];
    const { container } = renderRoles(
      <RoleWorkspace
        companyId={id}
        locale="en"
        mayManage
        mayReadCatalogue
        mode="detail"
        onActivate={vi.fn()}
        onAssign={vi.fn()}
        onCreate={vi.fn()}
        onDeactivate={vi.fn()}
        onRemove={vi.fn()}
        onUpdate={vi.fn()}
        permissions={permissions}
        role={role}
        state="submitting"
        submitting
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Permission catalogue" }),
    ).toBeVisible();
    expect(screen.getByText(Permission.SecurityRoleManage)).toHaveAttribute(
      "data-high-risk",
      "true",
    );
    expect(screen.getByText("High privilege")).toBeVisible();
    const assignmentButtons = screen.getAllByRole("button", {
      name: "Assign",
    });
    expect(assignmentButtons).toHaveLength(2);
    assignmentButtons.forEach((button) => {
      expect(button).toBeDisabled();
    });
    expect(
      screen.queryByRole("heading", { name: "One moment" }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Edit role" })).toHaveAttribute(
      "href",
      `/security/roles/${id}/edit`,
    );
    expect(
      container.querySelectorAll(".role-permission-domain-card"),
    ).toHaveLength(1);
    expect(
      container.querySelectorAll(".role-permission-resource-card"),
    ).toHaveLength(2);
  });

  it("keeps the exact permission identity when assigning from the Arabic catalogue", async () => {
    const user = userEvent.setup();
    const role = adaptRoleDetail({
      id,
      ikalCompanyId: id,
      code: "ops.manager",
      nameEn: "Operations Manager",
      nameAr: "مدير العمليات",
      status: "ACTIVE",
      permissions: [],
    });
    const permission = adaptPermissionCatalogueItem({
      id,
      code: Permission.SecurityRoleManage,
      domain: "security",
      resource: "role",
      action: "manage",
      descriptionEn: "Manage roles",
      descriptionAr: null,
    });
    const onAssign = vi.fn().mockResolvedValue(undefined);

    renderRoles(
      <RoleWorkspace
        companyId={id}
        locale="ar"
        mayManage
        mayReadCatalogue
        mode="detail"
        onActivate={vi.fn()}
        onAssign={onAssign}
        onCreate={vi.fn()}
        onDeactivate={vi.fn()}
        onRemove={vi.fn()}
        onUpdate={vi.fn()}
        permissions={[permission]}
        role={role}
        state="success"
      />,
    );

    expect(
      screen.getByRole("heading", { name: "الأمان والصلاحيات" }),
    ).toBeVisible();
    expect(screen.getByRole("heading", { name: "الأدوار" })).toBeVisible();
    expect(screen.getByText("إدارة الأدوار")).toBeVisible();
    expect(screen.getByText(Permission.SecurityRoleManage)).toBeVisible();

    await user.click(screen.getByRole("button", { name: "تعيين" }));
    await user.click(screen.getByRole("button", { name: "Confirm" }));

    expect(onAssign).toHaveBeenCalledOnce();
    expect(onAssign).toHaveBeenCalledWith(role.id, permission.id);
  });

  it("presents the edit workspace as elevated Material sections", () => {
    const role = adaptRoleDetail({
      id,
      ikalCompanyId: id,
      code: "ops.manager",
      nameEn: "Operations Manager",
      nameAr: "مدير العمليات",
      status: "ACTIVE",
      permissions: [],
    });
    const permissions = [
      adaptPermissionCatalogueItem({
        id,
        code: Permission.SecurityRoleManage,
        domain: "security",
        resource: "role",
        action: "manage",
        descriptionEn: "Manage roles",
        descriptionAr: "إدارة الأدوار",
      }),
    ];

    const { container } = renderRoles(
      <RoleWorkspace
        companyId={id}
        locale="en"
        mayManage
        mayReadCatalogue
        mode="edit"
        onActivate={vi.fn()}
        onAssign={vi.fn()}
        onCreate={vi.fn()}
        onDeactivate={vi.fn()}
        onRemove={vi.fn()}
        onUpdate={vi.fn()}
        permissions={permissions}
        role={role}
        state="success"
      />,
    );

    expect(
      screen.getByRole("heading", { name: "Edit role", level: 1 }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Update role identity" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Permission catalogue" }),
    ).toBeVisible();
    expect(container.querySelector(".role-overview-card")).not.toBeNull();
    expect(
      container.querySelector(".role-workspace-form--compact"),
    ).not.toBeNull();
    expect(
      container.querySelector(".role-permission-domain-card"),
    ).not.toBeNull();
    expect(
      container.querySelector(".role-permission-resource-card"),
    ).not.toBeNull();
    expect(
      container.querySelector(".role-permission-list > li"),
    ).not.toBeNull();
  });
});
