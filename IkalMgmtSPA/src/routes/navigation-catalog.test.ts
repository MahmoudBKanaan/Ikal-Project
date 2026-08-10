import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { developmentProfileFeatureFlags } from "@shared/config/feature-flags";

import { buildNavigationItems } from "./navigation-catalog";

const adminSession = Object.freeze({
  userId: "00000000-0000-0000-0000-000000000001",
  ikalCompanyId: "00000000-0000-0000-0000-000000000001",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: false,
  effectivePermissions: Object.freeze([
    "system.admin",
    "brand.read",
    "legal_entity.read",
    "outlet.read",
    "kitchen.read",
    "menu.read",
    "menu.modifier.manage",
    "loyalty.account.read",
    "orders.order.read",
    "delivery.task.read",
    "customer.read",
    "complaint.read",
    "recruitment.application.read",
    "hr.employee.read",
    "hr.employee.manage",
    "hr.request.read",
    "content.manage",
    "inventory.location.read",
    "security.user.read",
    "security.role.read",
    "security.scope.read",
    "audit.read",
    "audit.security.read",
    "analytics.executive.read",
    "config.read",
  ]),
  resolvedScopes: Object.freeze([]),
}) satisfies CurrentUserSession;

describe("permission-aware navigation catalogue", () => {
  it("exposes activated functions permitted by the backend session", () => {
    const items = buildNavigationItems(
      developmentProfileFeatureFlags,
      adminSession,
    );
    expect(items).toHaveLength(20);
    expect(items.map(({ path }) => path)).toEqual(
      expect.arrayContaining([
        "/dashboard",
        "/menus",
        "/complaints",
        "/recruitment/applications",
        "/orders",
        "/customers",
        "/security/users",
        "/audit/security-events",
      ]),
    );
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
