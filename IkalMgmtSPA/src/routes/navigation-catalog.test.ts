import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { developmentProfileFeatureFlags } from "@shared/config/feature-flags";

import { buildNavigationItems } from "./navigation-catalog";
import { Permission } from "@shared/permissions/permission-catalogue";

const adminSession = Object.freeze({
  userId: "00000000-0000-0000-0000-000000000001",
  ikalCompanyId: "00000000-0000-0000-0000-000000000001",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: false,
  effectivePermissions: Object.freeze([
    Permission.SystemAdmin,
    Permission.BrandRead,
    Permission.LegalEntityRead,
    Permission.OutletRead,
    Permission.KitchenRead,
    Permission.MenuRead,
    Permission.MenuModifierManage,
    Permission.LoyaltyAccountRead,
    Permission.OrdersOrderRead,
    Permission.DeliveryTaskRead,
    Permission.CustomerRead,
    Permission.ComplaintRead,
    Permission.RecruitmentApplicationRead,
    Permission.HrEmployeeRead,
    Permission.HrEmployeeManage,
    Permission.HrRequestRead,
    Permission.ContentManage,
    Permission.InventoryRead,
    Permission.SecurityUserRead,
    Permission.SecurityRoleRead,
    Permission.SecurityScopeRead,
    Permission.AuditRead,
    Permission.AuditSecurityRead,
    Permission.AnalyticsExecutiveRead,
    Permission.ConfigRead,
    Permission.VatRead,
    Permission.ZatcaManage,
  ]),
  resolvedScopes: Object.freeze([]),
}) satisfies CurrentUserSession;

describe("permission-aware navigation catalogue", () => {
  it("exposes activated functions permitted by the backend session", () => {
    const items = buildNavigationItems(
      developmentProfileFeatureFlags,
      adminSession,
    );
    expect(items.length).toBeGreaterThanOrEqual(24);
    expect(items.map(({ path }) => path)).toEqual(
      expect.arrayContaining([
        "/dashboard",
        "/menus",
        "/complaints",
        "/recruitment/applications",
        "/orders",
        "/customers",
        "/inventory",
        "/security/users",
        "/audit/security-events",
        "/finance/tax",
      ]),
    );
  });

  it("orders scope navigation by organization hierarchy", () => {
    const scopeItems = buildNavigationItems(
      developmentProfileFeatureFlags,
      adminSession,
    ).filter(({ group }) => group.en === "Scope");

    expect(scopeItems.map(({ path }) => path)).toEqual([
      "/scope/legal-entities",
      "/scope/brands",
      "/scope/outlets",
    ]);
    expect(
      scopeItems.find(({ path }) => path === "/scope/outlets")?.label,
    ).toEqual({ en: "Branches", ar: "الفروع" });
  });

  it("keeps the operations pages in the operator workflow order", () => {
    const operationsItems = buildNavigationItems(
      developmentProfileFeatureFlags,
      {
        ...adminSession,
        effectivePermissions: [
          Permission.MenuRead,
          Permission.MenuModifierManage,
          Permission.OrdersOrderRead,
          Permission.PromotionRead,
          Permission.LoyaltyAccountRead,
          Permission.DeliveryRead,
          Permission.PlatformOrderManage,
        ],
      },
    ).filter(({ group }) => group.en === "Operations");

    expect(operationsItems.map(({ path }) => path)).toEqual([
      "/menus",
      "/menu/modifiers",
      "/orders",
      "/marketing/offers",
      "/marketing/loyalty",
      "/delivery",
      "/platform-orders",
    ]);
  });

  it("orders the security pages by the administrative workflow", () => {
    const securityItems = buildNavigationItems(
      developmentProfileFeatureFlags,
      adminSession,
    ).filter(({ group }) => group.en === "Security");

    expect(securityItems.map(({ path }) => path)).toEqual([
      "/security/scopes",
      "/security/roles",
      "/security/users",
      "/settings/security/authentication",
      "/audit/events",
      "/audit/security-events",
    ]);
  });

  it("exposes separate Ikal and Luqma content workspaces", () => {
    const managementContent = buildNavigationItems(
      developmentProfileFeatureFlags,
      adminSession,
    ).filter(({ id }) => id === "ikal-content" || id === "luqma-content");

    expect(
      managementContent.map(({ path, label }) => ({ path, label })),
    ).toEqual([
      {
        path: "/content/ikal",
        label: { en: "Ikal Content", ar: "محتوى إيكال" },
      },
      {
        path: "/content/luqma",
        label: { en: "Luqma Content", ar: "محتوى لقمة" },
      },
    ]);
  });

  it("does not expose links without a session, permission, or active flag", () => {
    expect(buildNavigationItems(developmentProfileFeatureFlags, null)).toEqual(
      [],
    );
    expect(
      buildNavigationItems(
        { ...developmentProfileFeatureFlags, menuList: false },
        { ...adminSession, effectivePermissions: [] },
      ),
    ).toEqual([]);
  });
});
