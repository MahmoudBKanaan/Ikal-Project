import type { ApiSuccess } from "@shared/api/contracts/api-response";
import { AuthClient } from "./auth-client";
const meta = {
  requestId: "r",
  timestamp: "2026-01-01T00:00:00Z",
  locale: "en",
  direction: "LTR",
} as const;
const login = {
  userId: "u",
  ikalCompanyId: "c",
  userType: "INTERNAL",
  mfaRequired: false,
  passwordResetRequired: false,
};
describe("authentication client", () => {
  it("routes every operation through the central transport", async () => {
    const paths: string[] = [];
    const transport = {
      request: <T>(request: {
        path: string;
        parseData: (value: unknown) => T;
      }): Promise<ApiSuccess<T>> => {
        paths.push(request.path);
        const raw =
          request.path.endsWith("/login") || request.path.endsWith("/verify")
            ? login
            : request.path.endsWith("/session")
              ? {
                  ...login,
                  status: "ACTIVE",
                  mfaEnabled: true,
                  effectivePermissions: [],
                  resolvedScopes: [],
                }
              : request.path.endsWith("/logout")
                ? { loggedOut: true }
                : request.path.includes("password-reset/request")
                  ? { accepted: true }
                  : request.path.endsWith("/confirm")
                    ? { confirmed: true }
                    : request.path.includes("whatsapp/request")
                      ? { verificationId: "v" }
                      : { refreshToken: "opaque" };
        return Promise.resolve({
          success: true,
          data: request.parseData(raw),
          error: null,
          meta,
        });
      },
    };
    const client = new AuthClient(transport, () => "en");
    await client.login("a@b.test", "secret");
    await client.refresh("opaque");
    await client.logout("opaque");
    await client.requestPasswordReset("a@b.test");
    await client.confirmPasswordReset("t", "password");
    await client.requestWhatsAppOtp("+966");
    await client.verifyWhatsAppOtp("v", "123456");
    await client.loadSession();
    expect(paths).toHaveLength(8);
  });
});
