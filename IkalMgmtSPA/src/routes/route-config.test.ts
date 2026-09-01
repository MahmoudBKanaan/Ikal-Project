import { describe, expect, it } from "vitest";

import {
  employeeEditIdFromPath,
  onboardingIdFromPath,
  salaryEmployeeIdFromPath,
  terminationIdFromPath,
  hrRequestIdFromPath,
  resolveRoute,
  routeDefinitions,
  wasteEventIdFromPath,
  attendanceRecordIdFromPath,
  attendanceShiftIdFromPath,
  attendanceCorrectionIdFromPath,
  kitchenIdFromPath,
} from "./route-config";

describe("login route", () => {
  it("registers the concealed kitchen edit page", () => {
    const id = "00000000-0000-4000-8000-000000000022";
    expect(resolveRoute(`/brands/kitchens/${id}/edit`)).toBe("kitchen-editor");
    expect(kitchenIdFromPath(`/brands/kitchens/${id}/edit`)).toBe(id);
    expect(resolveRoute("/brands/kitchens/not-a-kitchen/edit")).toBe(
      "not-found",
    );
  });

  it("registers canonical IFM-43 attendance routes and conceals guessed IDs", () => {
    const id = "00000000-0000-4000-8000-000000000043";
    expect(resolveRoute("/hr/attendance/records")).toBe("attendance-records");
    expect(resolveRoute(`/hr/attendance/records/${id}`)).toBe(
      "attendance-record-detail",
    );
    expect(resolveRoute(`/hr/attendance/shifts/${id}/edit`)).toBe(
      "attendance-shift-editor",
    );
    expect(resolveRoute(`/hr/attendance/corrections/${id}`)).toBe(
      "attendance-correction-detail",
    );
    expect(attendanceRecordIdFromPath(`/hr/attendance/records/${id}`)).toBe(id);
    expect(attendanceShiftIdFromPath(`/hr/attendance/shifts/${id}/edit`)).toBe(
      id,
    );
    expect(
      attendanceCorrectionIdFromPath(`/hr/attendance/corrections/${id}`),
    ).toBe(id);
    expect(resolveRoute("/hr/attendance/records/guessed-id")).toBe("not-found");
  });

  it("registers canonical IFM-42 waste queue, editor, and concealed UUID detail routes", () => {
    const id = "00000000-0000-4000-8000-000000000042";
    expect(resolveRoute("/inventory/waste")).toBe("waste");
    expect(resolveRoute("/inventory/waste/new")).toBe("waste-create");
    expect(resolveRoute(`/inventory/waste/${id}`)).toBe("waste-detail");
    expect(resolveRoute(`/inventory/waste/${id}/edit`)).toBe("waste-editor");
    expect(wasteEventIdFromPath(`/inventory/waste/${id}`)).toBe(id);
    expect(resolveRoute("/inventory/waste/guessed-id")).toBe("not-found");
  });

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

  it("does not register quarantined OTP or forgot-password aliases", () => {
    expect(resolveRoute("/auth/otp")).toBe("not-found");
    expect(resolveRoute("/auth/forgot-password")).toBe("not-found");
    expect(resolveRoute("/products")).toBe("not-found");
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
    expect(resolveRoute("/recruitment/jobs")).toBe("job-list");
    expect(resolveRoute("/recruitment/jobs/new")).toBe("job-create");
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

  it("registers dedicated organization management routes separately from selectors", () => {
    expect(resolveRoute("/brands/legal-entities")).toBe(
      "legal-entities-management",
    );
    expect(resolveRoute("/brands/outlets")).toBe("outlets-management");
    expect(resolveRoute("/brands/kitchens")).toBe("kitchens-management");
    expect(resolveRoute("/scope/legal-entities")).toBe("legal-entity-selector");
    expect(resolveRoute("/scope/outlets")).toBe("branch-selector");
  });

  it("registers the private menu-list deep link", () => {
    expect(resolveRoute("/menus")).toBe("menu-list");
    expect(resolveRoute("/menus/00000000-0000-4000-8000-000000000001")).toBe(
      "menu-detail",
    );
    expect(resolveRoute("/menus/15fce5a0-ded7-9732-0ddf-16e07ba0c8ac")).toBe(
      "menu-detail",
    );
    expect(resolveRoute("/menus/6216f012-0365-13a5-ebe7-bf66e8f8e58e")).toBe(
      "menu-detail",
    );
    expect(resolveRoute("/menus/not-a-uuid")).toBe("not-found");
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
    expect(resolveRoute("/marketing/offers")).toBe("offers-editor");
    expect(routeDefinitions).toContainEqual({
      id: "offers-editor",
      path: "/marketing/offers",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
    expect(resolveRoute("/marketing/offers/new")).toBe("offer-campaign-create");
    expect(
      resolveRoute("/marketing/offers/00000000-0000-4000-8000-000000000001"),
    ).toBe("offer-campaign-detail");
    expect(resolveRoute("/marketing/offers/not-an-id")).toBe("not-found");
  });

  it("registers IFM-16 blacklist queue, detail, and editor routes", () => {
    expect(resolveRoute("/customers/blacklist")).toBe("blacklist");
    expect(resolveRoute("/customers/blacklist/new")).toBe("blacklist-create");
    expect(
      resolveRoute("/customers/blacklist/00000000-0000-4000-8000-000000000016"),
    ).toBe("blacklist-detail");
    expect(
      resolveRoute(
        "/customers/blacklist/00000000-0000-4000-8000-000000000016/edit",
      ),
    ).toBe("blacklist-editor");
    expect(resolveRoute("/customers/blacklist/not-an-id")).toBe("not-found");
  });

  it("registers only UUID Order Detail deep links", () => {
    expect(resolveRoute("/orders/new")).toBe("cashier-order-create");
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
    expect(resolveRoute("/delivery/zones")).toBe("delivery-zones");
    expect(resolveRoute("/delivery/carriers")).toBe("carrier-management");
    expect(resolveRoute("/delivery/00000000-0000-4000-8000-000000000019")).toBe(
      "delivery-detail",
    );
    expect(resolveRoute("/delivery/not-an-id")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "delivery-board",
      path: "/delivery",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy Inventory route", () => {
    expect(resolveRoute("/inventory")).toBe("storage-locations");
    expect(routeDefinitions).toContainEqual({
      id: "storage-locations",
      path: "/inventory",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers dedicated purchasing queue, editor, detail, and receipt routes", () => {
    const id = "00000000-0000-4000-8000-000000000041";
    expect(resolveRoute("/purchasing")).toBe("purchasing");
    expect(resolveRoute("/purchasing/suppliers")).toBe("purchasing-suppliers");
    expect(resolveRoute("/purchasing/purchase-orders")).toBe("purchase-orders");
    expect(resolveRoute("/purchasing/purchase-orders/new")).toBe(
      "purchase-order-create",
    );
    expect(resolveRoute(`/purchasing/purchase-orders/${id}`)).toBe(
      "purchase-order-detail",
    );
    expect(resolveRoute(`/purchasing/purchase-orders/${id}/edit`)).toBe(
      "purchase-order-editor",
    );
    expect(resolveRoute(`/purchasing/purchase-orders/${id}/receipts/new`)).toBe(
      "goods-receipt-create",
    );
    expect(resolveRoute("/purchasing/goods-receipts")).toBe("goods-receipts");
    expect(resolveRoute(`/purchasing/goods-receipts/${id}`)).toBe(
      "goods-receipt-detail",
    );
    expect(resolveRoute("/purchasing/purchase-orders/not-an-id")).toBe(
      "not-found",
    );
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
    expect(resolveRoute("/security/roles/new")).toBe("roles-create");
    expect(
      resolveRoute("/security/roles/00000000-0000-4000-8000-000000000025"),
    ).toBe("roles-detail");
    expect(
      resolveRoute("/security/roles/00000000-0000-4000-8000-000000000025/edit"),
    ).toBe("roles-editor");
    expect(resolveRoute("/security/roles/not-an-id")).toBe("not-found");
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
    expect(
      resolveRoute("/complaints/00000000-0000-0000-0000-000000000020"),
    ).toBe("complaint-detail");
    expect(resolveRoute("/complaints/not-a-uuid")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "complaints",
      path: "/complaints",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
    expect(routeDefinitions).toContainEqual({
      id: "complaint-detail",
      path: "/complaints/:complaintId",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers IFM-21 content list, detail, editor, and collection routes", () => {
    expect(resolveRoute("/content/ikal")).toBe("ikal-content");
    expect(resolveRoute("/content/ikal/pages/new")).toBe("content-page-create");
    expect(
      resolveRoute("/content/ikal/pages/00000000-0000-4000-8000-000000000021"),
    ).toBe("content-page-detail");
    expect(
      resolveRoute(
        "/content/ikal/pages/00000000-0000-4000-8000-000000000021/edit",
      ),
    ).toBe("content-page-editor");
    expect(resolveRoute("/content/ikal/pages/not-an-id")).toBe("not-found");
    expect(resolveRoute("/content/ikal/banners")).toBe("content-banners");
    expect(resolveRoute("/content/ikal/faqs")).toBe("content-faqs");
    expect(resolveRoute("/content/ikal/legal")).toBe("content-legal");
    expect(resolveRoute("/content/ikal/contact-messages")).toBe(
      "content-contact-messages",
    );
    expect(
      resolveRoute(
        "/content/ikal/contact-messages/00000000-0000-4000-8000-000000000021",
      ),
    ).toBe("content-contact-message-detail");
    expect(resolveRoute("/content/luqma")).toBe("luqma-content");
    expect(routeDefinitions).toContainEqual({
      id: "ikal-content",
      path: "/content/ikal",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
    expect(routeDefinitions).toContainEqual({
      id: "luqma-content",
      path: "/content/luqma",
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

  it("registers canonical onboarding queue, create, and UUID detail routes", () => {
    const id = "00000000-0000-4000-8000-000000000001";
    expect(resolveRoute("/hr/onboarding")).toBe("hire-workflow");
    expect(resolveRoute("/hr/onboarding/new")).toBe("onboarding-create");
    expect(resolveRoute(`/hr/onboarding/${id}`)).toBe("onboarding-detail");
    expect(onboardingIdFromPath(`/hr/onboarding/${id}`)).toBe(id);
    expect(resolveRoute("/hr/onboarding/not-an-id")).toBe("not-found");
    expect(routeDefinitions).toContainEqual({
      id: "hire-workflow",
      path: "/hr/onboarding",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers canonical termination queue/create/detail routes", () => {
    const id = "00000000-0000-4000-8000-000000000001";
    expect(resolveRoute("/hr/terminations")).toBe("termination-workflow");
    expect(resolveRoute("/hr/terminations/new")).toBe("termination-create");
    expect(resolveRoute(`/hr/terminations/${id}`)).toBe("termination-detail");
    expect(terminationIdFromPath(`/hr/terminations/${id}`)).toBe(id);
    expect(resolveRoute("/hr/terminations/not-an-id")).toBe("not-found");
    expect(terminationIdFromPath("/hr/terminations/not-an-id")).toBeNull();
    expect(routeDefinitions).toContainEqual({
      id: "termination-workflow",
      path: "/hr/terminations",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });

  it("registers the private lazy HR Requests route", () => {
    const id = "00000000-0000-4000-8000-000000000001";
    expect(resolveRoute("/hr/requests")).toBe("hr-requests");
    expect(resolveRoute(`/hr/requests/${id}`)).toBe("hr-request-detail");
    expect(hrRequestIdFromPath(`/hr/requests/${id}`)).toBe(id);
    expect(resolveRoute("/hr/requests/not-an-id")).toBe("not-found");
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

  it("registers the private lazy tax / ZATCA simulator route", () => {
    expect(resolveRoute("/finance/tax")).toBe("tax-simulator");
    expect(routeDefinitions).toContainEqual({
      id: "tax-simulator",
      path: "/finance/tax",
      public: false,
      navigation: "application-entry",
      lazy: true,
    });
  });
});
