import { describe, expect, it } from "vitest";

import {
  employeeEditIdFromPath,
  salaryEmployeeIdFromPath,
  terminationEmployeeIdFromPath,
  resolveRoute,
  routeDefinitions,
} from "./route-config";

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

  it("registers the private Permission Scopes deep link", () => {
    expect(resolveRoute("/security/scopes")).toBe("scopes");
    expect(routeDefinitions).toContainEqual({
      id: "scopes",
      path: "/security/scopes",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers only UUID Hiring Post Editor deep links", () => {
    expect(
      resolveRoute(
        "/recruitment/jobs/00000000-0000-4000-8000-000000000001/edit",
      ),
    ).toBe("hiring-post-editor");
    expect(resolveRoute("/recruitment/jobs/not-a-job/edit")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "hiring-post-editor",
      path: "/recruitment/jobs/:jobId/edit",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private Applications List deep link", () => {
    expect(resolveRoute("/recruitment/applications")).toBe("applications-list");
    expect(routeDefinitions).toContainEqual({
      id: "applications-list",
      path: "/recruitment/applications",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private Employee List deep link", () => {
    expect(resolveRoute("/hr/employees")).toBe("employee-list");
    expect(routeDefinitions).toContainEqual({
      id: "employee-list",
      path: "/hr/employees",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers only UUID Employee Detail deep links", () => {
    expect(
      resolveRoute("/hr/employees/00000000-0000-4000-8000-000000000001"),
    ).toBe("employee-detail");
    expect(resolveRoute("/hr/employees/not-an-id")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "employee-detail",
      path: "/hr/employees/:employeeId",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers only UUID Application Detail deep links", () => {
    expect(
      resolveRoute(
        "/recruitment/applications/00000000-0000-4000-8000-000000000001",
      ),
    ).toBe("application-detail");
    expect(resolveRoute("/recruitment/applications/not-an-id")).toBe(
      "not-found",
    );
    expect(routeDefinitions).toContainEqual({
      id: "application-detail",
      path: "/recruitment/applications/:applicationId",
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

  it("registers the private lazy Delivery Board route", () => {
    expect(resolveRoute("/delivery")).toBe("delivery-board");
    expect(routeDefinitions).toContainEqual({
      id: "delivery-board",
      path: "/delivery",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Storage Locations route", () => {
    expect(resolveRoute("/storage-locations")).toBe("storage-locations");
    expect(routeDefinitions).toContainEqual({
      id: "storage-locations",
      path: "/storage-locations",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Users route", () => {
    expect(resolveRoute("/security/users")).toBe("users");
    expect(routeDefinitions).toContainEqual({
      id: "users",
      path: "/security/users",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Roles route", () => {
    expect(resolveRoute("/security/roles")).toBe("roles");
    expect(routeDefinitions).toContainEqual({
      id: "roles",
      path: "/security/roles",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Complaints route", () => {
    expect(resolveRoute("/complaints")).toBe("complaints");
    expect(routeDefinitions).toContainEqual({
      id: "complaints",
      path: "/complaints",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Public Content route", () => {
    expect(resolveRoute("/content")).toBe("public-content");
    expect(routeDefinitions).toContainEqual({
      id: "public-content",
      path: "/content",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Brands Management route", () => {
    expect(resolveRoute("/brands")).toBe("brands-management");
    expect(routeDefinitions).toContainEqual({
      id: "brands-management",
      path: "/brands",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private UUID-only lazy Employee Form route", () => {
    const id = "00000000-0000-4000-8000-000000000001";
    expect(resolveRoute(`/hr/employees/${id}/edit`)).toBe("employee-form");
    expect(employeeEditIdFromPath(`/hr/employees/${id}/edit`)).toBe(id);
    expect(resolveRoute("/hr/employees/not-an-id/edit")).toBe("not-found");
    expect(employeeEditIdFromPath("/hr/employees/not-an-id/edit")).toBeNull();
    expect(routeDefinitions).toContainEqual({
      id: "employee-form",
      path: "/hr/employees/:employeeId/edit",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the quarantined UUID-only lazy Salary Profile route", () => {
    const id = "00000000-0000-4000-8000-000000000001";
    expect(resolveRoute(`/hr/employees/${id}/salary`)).toBe("salary-profile");
    expect(salaryEmployeeIdFromPath(`/hr/employees/${id}/salary`)).toBe(id);
    expect(resolveRoute("/hr/employees/not-an-id/salary")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "salary-profile",
      path: "/hr/employees/:employeeId/salary",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Hire Workflow route", () => {
    expect(resolveRoute("/hr/hire")).toBe("hire-workflow");
    expect(routeDefinitions).toContainEqual({
      id: "hire-workflow",
      path: "/hr/hire",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the quarantined UUID-only lazy Termination Workflow route", () => {
    const id = "00000000-0000-4000-8000-000000000001";
    expect(resolveRoute(`/hr/termination/${id}`)).toBe("termination-workflow");
    expect(terminationEmployeeIdFromPath(`/hr/termination/${id}`)).toBe(id);
    expect(resolveRoute("/hr/termination/not-an-id")).toBe("not-found");
    expect(
      terminationEmployeeIdFromPath("/hr/termination/not-an-id"),
    ).toBeNull();
    expect(routeDefinitions).toContainEqual({
      id: "termination-workflow",
      path: "/hr/termination/:employeeId",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy HR Requests route", () => {
    expect(resolveRoute("/hr/requests")).toBe("hr-requests");
    expect(routeDefinitions).toContainEqual({
      id: "hr-requests",
      path: "/hr/requests",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Audit Events route", () => {
    expect(resolveRoute("/audit/events")).toBe("audit-events");
    expect(routeDefinitions).toContainEqual({
      id: "audit-events",
      path: "/audit/events",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });
});
