import { oidcCallbackRecoveryPath } from "./oidc-callback-recovery";

describe("OIDC callback recovery", () => {
  it("routes an anonymous silent-session probe directly to interactive login", () => {
    expect(
      oidcCallbackRecoveryPath(
        "http://127.0.0.1:6002/auth/callback?error=login_required&state=opaque&iss=http%3A%2F%2Flocalhost%3A18080%2Frealms%2Fikal-dev",
      ),
    ).toBe("/auth/login");
  });

  it.each([
    "http://127.0.0.1:6002/auth/callback?code=authorization-code&state=opaque",
    "http://127.0.0.1:6002/auth/callback?error=interaction_required&state=opaque",
    "http://127.0.0.1:6002/auth/callback?error=access_denied&state=opaque",
  ])("leaves actionable callback result %s to the OIDC client", (url) => {
    expect(oidcCallbackRecoveryPath(url)).toBeNull();
  });
});
