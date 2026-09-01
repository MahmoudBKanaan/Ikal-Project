import { describe, expect, it, vi } from "vitest";

import { OidcPkceClient } from "./oidc-client";
import type { OidcRuntimeConfig } from "./runtime-config";

const config: OidcRuntimeConfig = {
  issuer: "http://localhost:18080/realms/ikal-dev",
  managementClientId: "ikal-management-spa",
  authorizationEndpoint:
    "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/auth",
  tokenEndpoint:
    "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/token",
  endSessionEndpoint:
    "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/logout",
  pkceMethod: "S256",
  availableModules: [],
};

function tokenWithClaims(overrides: Record<string, unknown> = {}): string {
  return `header.${btoa(
    JSON.stringify({
      nonce: "nonce",
      iss: config.issuer,
      aud: config.managementClientId,
      exp: Math.floor(Date.now() / 1000) + 300,
      ...overrides,
    }),
  )}.signature`;
}

const idToken = tokenWithClaims();

function seedTransaction(returnPath = "/orders") {
  sessionStorage.setItem(
    "ikal.ifm.oidc.transaction",
    JSON.stringify({
      state: "expected-state",
      nonce: "nonce",
      verifier: "verifier",
      returnPath,
      createdAt: Date.now(),
    }),
  );
}

describe("OIDC PKCE client", () => {
  it("exchanges only public-client PKCE callback values", async () => {
    const returnPath = "/orders?view=timeline#payment";
    seedTransaction(returnPath);
    const request = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          access_token: "access",
          refresh_token: "refresh",
          id_token: idToken,
          expires_in: 60,
        }),
        { status: 200 },
      ),
    );
    const client = new OidcPkceClient(config, request);
    await expect(
      client.handleCallback(
        new URL(
          "http://localhost/auth/callback?code=code&state=expected-state",
        ),
      ),
    ).resolves.toEqual({ kind: "authenticated", returnPath });
    const init = request.mock.calls[0]?.[1] as RequestInit | undefined;
    const body = init?.body as URLSearchParams;
    expect(body.get("code_verifier")).toBe("verifier");
    expect(body.get("client_id")).toBe("ikal-management-spa");
    expect(body.has("client_secret")).toBe(false);
    const headers = new Headers();
    await client.sessionStrategy.authorize(headers, "GET");
    expect(headers.get("Authorization")).toBe("Bearer access");
  });

  it("single-flights concurrent refresh and clears state on failure", async () => {
    seedTransaction();
    const request = vi
      .fn()
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            access_token: "access",
            refresh_token: "refresh",
            expires_in: 60,
            id_token: idToken,
          }),
          { status: 200 },
        ),
      )
      .mockResolvedValue(new Response(null, { status: 401 }));
    const client = new OidcPkceClient(config, request);
    await client.handleCallback(
      new URL("http://localhost/auth/callback?code=code&state=expected-state"),
    );
    const expired = vi.fn();
    window.addEventListener("ikal:session-expired", expired);
    await expect(
      Promise.all([client.refresh(), client.refresh(), client.refresh()]),
    ).resolves.toEqual([false, false, false]);
    expect(request).toHaveBeenCalledTimes(2);
    expect(expired).toHaveBeenCalledOnce();
    const headers = new Headers();
    await client.sessionStrategy.authorize(headers, "GET");
    expect(headers.has("Authorization")).toBe(false);
    window.removeEventListener("ikal:session-expired", expired);
  });

  it.each([
    ["issuer", { iss: "https://attacker.invalid/realm" }],
    ["audience", { aud: "another-client" }],
    ["expiry", { exp: 1 }],
  ])("rejects an ID token with an invalid %s", async (_label, claims) => {
    seedTransaction();
    const request = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          access_token: "access",
          refresh_token: "refresh",
          id_token: tokenWithClaims(claims),
          expires_in: 60,
        }),
        { status: 200 },
      ),
    );
    const client = new OidcPkceClient(config, request);
    await expect(
      client.handleCallback(
        new URL(
          "http://localhost/auth/callback?code=code&state=expected-state",
        ),
      ),
    ).resolves.toEqual({ kind: "error" });
    const headers = new Headers();
    await client.sessionStrategy.authorize(headers, "GET");
    expect(headers.has("Authorization")).toBe(false);
  });

  it("uses prompt=none for storage-free refresh restoration", async () => {
    const assigned: URL[] = [];
    const client = new OidcPkceClient(config, undefined, (url) => {
      assigned.push(url);
    });
    void client.beginAuthorization("/orders", { prompt: "none" });
    await vi.waitFor(() => {
      expect(assigned).toHaveLength(1);
    });
    expect(assigned[0]?.searchParams.get("prompt")).toBe("none");
  });

  it("never restores a successful login to an authentication control route", async () => {
    const assigned: URL[] = [];
    const client = new OidcPkceClient(config, undefined, (url) => {
      assigned.push(url);
    });

    void client.beginAuthorization("/auth/login");
    await vi.waitFor(() => {
      expect(assigned).toHaveLength(1);
    });

    const transaction = JSON.parse(
      sessionStorage.getItem("ikal.ifm.oidc.transaction") ?? "null",
    ) as { returnPath?: string } | null;
    expect(transaction?.returnPath).toBe("/");
  });
});
