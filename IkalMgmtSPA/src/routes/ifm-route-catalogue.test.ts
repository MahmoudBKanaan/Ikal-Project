import { describe, expect, it } from "vitest";

import {
  canonicalizePath,
  operationalCataloguePaths,
  quarantinedPaths,
  supportRedirectTarget,
} from "./ifm-route-catalogue";
import { routeDefinitions } from "./route-config";

describe("IFM v3.1 operational route registry", () => {
  it("contains only canonical catalogue paths and intentional support routes", () => {
    const allowed = operationalCataloguePaths();
    const operational = routeDefinitions.map((route) => route.path);
    expect(operational.every((path) => allowed.has(path))).toBe(true);
    expect(operational.filter((path) => !allowed.has(path))).toEqual([]);
  });

  it("does not register quarantined paths", () => {
    const operational = new Set(routeDefinitions.map((route) => route.path));
    for (const quarantined of quarantinedPaths) {
      expect(operational.has(quarantined.path)).toBe(false);
    }
  });

  it("redirects the forgot-password alias without registering it", () => {
    expect(supportRedirectTarget("/auth/forgot-password")).toBe(
      "/auth/password-reset",
    );
    expect(supportRedirectTarget("/auth/otp")).toBeNull();
    expect(canonicalizePath("/auth/forgot-password")).toBe(
      "/auth/password-reset",
    );
    expect(canonicalizePath("/auth/otp")).toBe("/auth/otp");
  });
});
