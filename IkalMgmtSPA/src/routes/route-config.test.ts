import { describe, expect, it } from "vitest";

import { resolveRoute, routeDefinitions } from "./route-config";

describe("login route", () => {
  it("resolves direct refresh at the canonical public path", () => {
    expect(resolveRoute("/auth/login")).toBe("login");
    expect(routeDefinitions).toContainEqual({
      id: "login",
      path: "/auth/login",
      public: true,
      navigation: "auth-entry",
      lazy: true,
    });
  });

  it("fails closed for unknown paths", () => {
    expect(resolveRoute("/auth/login/extra")).toBe("not-found");
  });

  it("registers the public password-reset deep link", () => {
    expect(resolveRoute("/auth/password-reset")).toBe("password-reset");
    expect(routeDefinitions).toContainEqual({
      id: "password-reset",
      path: "/auth/password-reset",
      public: true,
      navigation: "auth-entry",
      lazy: true,
    });
  });

  it("registers the public OTP deep link", () => {
    expect(resolveRoute("/auth/otp")).toBe("otp");
  });

  it("registers the private dashboard deep link", () => {
    expect(resolveRoute("/dashboard")).toBe("dashboard");
    expect(routeDefinitions).toContainEqual({
      id: "dashboard",
      path: "/dashboard",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private brand-selector deep link", () => {
    expect(resolveRoute("/scope/brands")).toBe("brand-selector");
    expect(routeDefinitions).toContainEqual({
      id: "brand-selector",
      path: "/scope/brands",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private legal-entity-selector deep link", () => {
    expect(resolveRoute("/scope/legal-entities")).toBe("legal-entity-selector");
  });

  it("registers the private branch-selector deep link", () => {
    expect(resolveRoute("/scope/outlets")).toBe("branch-selector");
  });

  it("registers the private menu-list deep link", () => {
    expect(resolveRoute("/menus")).toBe("menu-list");
    expect(resolveRoute("/menus/00000000-0000-4000-8000-000000000001")).toBe(
      "menu-detail",
    );
  });

  it("registers only UUID item-editor deep links", () => {
    expect(
      resolveRoute("/menu/items/00000000-0000-4000-8000-000000000001/edit"),
    ).toBe("item-editor");
    expect(resolveRoute("/menu/items/not-an-id/edit")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "item-editor",
      path: "/menu/items/:itemId/edit",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers only UUID Price Editor deep links", () => {
    expect(
      resolveRoute("/menu/items/00000000-0000-4000-8000-000000000001/prices"),
    ).toBe("price-editor");
    expect(resolveRoute("/menu/items/not-an-id/prices")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "price-editor",
      path: "/menu/items/:itemId/prices",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private Modifier Editor route", () => {
    expect(resolveRoute("/menu/modifiers")).toBe("modifier-editor");
    expect(routeDefinitions).toContainEqual({
      id: "modifier-editor",
      path: "/menu/modifiers",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private Offers Editor route", () => {
    expect(resolveRoute("/offers")).toBe("offers-editor");
    expect(routeDefinitions).toContainEqual({
      id: "offers-editor",
      path: "/offers",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers only UUID Order Detail deep links", () => {
    expect(resolveRoute("/orders/00000000-0000-4000-8000-000000000001")).toBe(
      "order-detail",
    );
    expect(resolveRoute("/orders/not-an-id")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "order-detail",
      path: "/orders/:orderId",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });
});
