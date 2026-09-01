import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { Permission } from "./permission-catalogue";
import { allows, normalizePermissionSet } from "./permission-set";
import { guardRoute } from "./route-guard";

const session = {
  userId: "u",
  ikalCompanyId: "c",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  effectivePermissions: [Permission.OrdersOrderRead, Permission.ComplaintReply],
  resolvedScopes: [{ type: "BRAND", resourceId: "brand-1" }],
} satisfies CurrentUserSession;

describe("permission and scope guards", () => {
  it("uses normalized backend codes and exact scopes", () => {
    expect([
      ...normalizePermissionSet([
        " orders.order.read ",
        "crm.customer.export",
        Permission.ComplaintReply,
      ]),
    ]).toEqual([Permission.OrdersOrderRead, Permission.ComplaintReply]);
    const requirement = {
      permission: Permission.OrdersOrderRead,
      scope: { type: "BRAND", resourceId: "brand-1" },
    } as const;
    expect(allows(session, requirement)).toBe(true);
    expect(guardRoute(null, requirement)).toBe("login");
    expect(
      guardRoute(session, {
        ...requirement,
        permission: Permission.OrdersOrderRefund,
      }),
    ).toBe("forbidden");
  });

  it("does not treat tenant context as an assigned company scope", () => {
    expect(
      allows(session, {
        permission: Permission.OrdersOrderRead,
        scope: { type: "IKAL_COMPANY", resourceId: session.ikalCompanyId },
      }),
    ).toBe(false);
  });
});
