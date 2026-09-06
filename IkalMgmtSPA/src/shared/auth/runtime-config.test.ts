import { describe, expect, it } from "vitest";

import { parseOidcRuntimeConfig } from "./runtime-config";
import { featureFlagsFromAvailableModules } from "@shared/config/feature-flags";

describe("OIDC runtime configuration", () => {
  it("accepts the canonical dev issuer and exposes no secret", () => {
    const config = parseOidcRuntimeConfig({
      issuer: "http://localhost:18080/realms/ikal-dev",
      managementClientId: "ikal-management-spa",
      authorizationEndpoint:
        "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/auth",
      tokenEndpoint:
        "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/token",
      endSessionEndpoint:
        "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/logout",
      pkceMethod: "S256",
      availableModules: ["menuList", "ordersBoard"],
    });
    expect(config.issuer).toContain("/realms/ikal-dev");
    expect(config).not.toHaveProperty("clientSecret");
    expect(config.availableModules).toEqual(["menuList", "ordersBoard"]);
  });

  it("accepts an RFC1918 issuer for LAN development", () => {
    const issuer = "http://192.168.8.3:18080/realms/ikal-dev";
    const config = parseOidcRuntimeConfig({
      issuer,
      managementClientId: "ikal-management-spa",
      authorizationEndpoint: `${issuer}/protocol/openid-connect/auth`,
      tokenEndpoint: `${issuer}/protocol/openid-connect/token`,
      endSessionEndpoint: `${issuer}/protocol/openid-connect/logout`,
      pkceMethod: "S256",
      availableModules: [],
    });
    expect(config.issuer).toBe(issuer);
  });

  it("rejects downgrade, foreign endpoints, and non-S256 PKCE", () => {
    const base = {
      issuer: "https://id.example.test/realms/ikal",
      managementClientId: "ikal-management-spa",
      authorizationEndpoint:
        "https://id.example.test/realms/ikal/protocol/openid-connect/auth",
      tokenEndpoint:
        "https://id.example.test/realms/ikal/protocol/openid-connect/token",
      endSessionEndpoint:
        "https://id.example.test/realms/ikal/protocol/openid-connect/logout",
      pkceMethod: "S256",
      availableModules: [],
    };
    expect(() =>
      parseOidcRuntimeConfig({
        ...base,
        tokenEndpoint: "https://evil.test/token",
      }),
    ).toThrow();
    expect(() =>
      parseOidcRuntimeConfig({ ...base, pkceMethod: "plain" }),
    ).toThrow();
    expect(() =>
      parseOidcRuntimeConfig({
        ...base,
        availableModules: ["unknownModule"],
      }),
    ).toThrow("unknown capability");
    expect(() =>
      parseOidcRuntimeConfig({ ...base, clientSecret: "must-not-exist" }),
    ).toThrow("client secret");
  });

  it("enables only modules published by backend runtime configuration", () => {
    const flags = featureFlagsFromAvailableModules(["menuList", "ordersBoard"]);
    expect(flags.menuList).toBe(true);
    expect(flags.ordersBoard).toBe(true);
    expect(flags.customerList).toBe(false);
  });
});
