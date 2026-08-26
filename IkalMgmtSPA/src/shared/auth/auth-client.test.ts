import type { ApiSuccess } from "@shared/api/contracts/api-response";
import { AuthClient } from "./auth-client";

const meta = {
  requestId: "r",
  timestamp: "2026-01-01T00:00:00Z",
  locale: "en",
  direction: "LTR",
} as const;

describe("authentication client", () => {
  it("uses only backend session, revocation, and reset contracts", async () => {
    const paths: string[] = [];
    const transport = {
      request: <T>(request: {
        path: string;
        parseData: (value: unknown) => T;
      }): Promise<ApiSuccess<T>> => {
        paths.push(request.path);
        const raw = request.path.endsWith("/session")
          ? {
              userId: "u",
              ikalCompanyId: "c",
              userType: "INTERNAL",
              status: "ACTIVE",
              mfaEnabled: true,
              devControlsAvailable: false,
              effectivePermissions: [],
              resolvedScopes: [],
            }
          : request.path.includes("password-reset/request")
            ? { accepted: true }
            : request.path.endsWith("/confirm")
              ? { confirmed: true }
              : { revoked: true };
        return Promise.resolve({
          success: true,
          data: request.parseData(raw),
          error: null,
          meta,
        });
      },
    };
    const client = new AuthClient(transport, () => "en");
    await client.revokeSession();
    await client.requestPasswordReset("a@b.test");
    await client.confirmPasswordReset("a@b.test", "t", "password");
    await client.loadSession();
    expect(paths).toEqual([
      "/api/v1/auth/session/revoke-all",
      "/api/v1/auth/password-reset/request",
      "/api/v1/auth/password-reset/confirm",
      "/api/v1/auth/session",
    ]);
  });
});
