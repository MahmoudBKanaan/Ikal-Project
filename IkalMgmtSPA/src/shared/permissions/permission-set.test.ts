import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { allows, normalizePermissionSet } from "./permission-set";
import { guardRoute } from "./route-guard";

const session = {
  userId: "u",
  ikalCompanyId: "c",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  effectivePermissions: [" orders.order.read ", "complaint.reply"],
  resolvedScopes: [{ type: "BRAND", resourceId: "brand-1" }],
} satisfies CurrentUserSession;

describe("permission and scope guards", () => {
  it("uses normalized backend codes and exact scopes", () => {
    expect([...normalizePermissionSet(session.effectivePermissions)]).toEqual([
      "orders.order.read",
      "complaint.reply",
    ]);
    const requirement = {
      permission: "orders.order.read",
      scope: { type: "BRAND", resourceId: "brand-1" },
    } as const;
    expect(allows(session, requirement)).toBe(true);
    expect(guardRoute(null, requirement)).toBe("login");
    expect(
      guardRoute(session, {
        ...requirement,
        permission: "orders.order.refund",
      }),
    ).toBe("forbidden");
  });
});
