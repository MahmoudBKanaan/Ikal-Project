import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { authorizedPrefetch } from "./authorized-prefetch";
import { Permission } from "./permission-catalogue";
import { allows } from "./permission-set";
const session = {
  userId: "u",
  ikalCompanyId: "c",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  effectivePermissions: [Permission.BrandRead],
  resolvedScopes: [{ type: "BRAND", resourceId: "b1" }],
} satisfies CurrentUserSession;
describe("authorization never expands", () => {
  it("prevents unauthorized visibility and prefetch", async () => {
    const prefetch = vi.fn(() => Promise.resolve());
    expect(allows(session, { permission: Permission.BrandManage })).toBe(false);
    expect(
      await authorizedPrefetch(
        session,
        { permission: Permission.BrandManage },
        prefetch,
      ),
    ).toBe(false);
    expect(
      await authorizedPrefetch(
        session,
        {
          permission: Permission.BrandRead,
          scope: { type: "BRAND", resourceId: "b2" },
        },
        prefetch,
      ),
    ).toBe(false);
    expect(prefetch).not.toHaveBeenCalled();
  });
});
