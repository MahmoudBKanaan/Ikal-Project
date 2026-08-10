import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { HrRequestsPage } from "./HrRequestsPage";
import {
  adaptHrRequest,
  hrRequestAccess,
  hrRequestExtendedContract,
  hrRequestInvalidationPolicy,
  hrRequestInvalidationTargets,
  hrRequestOperations,
  hrRequestsActivationGate,
  hrRequestsDisplayPolicy,
  hrRequestsPrivacyPolicy,
  hrRequestsQueryKey,
  hrRequestsScopePolicy,
  maskedHrRequestListTitle,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("HR Requests foundation", () => {
  it("adapts the implemented response into a frontend view model", () => {
    expect(
      adaptHrRequest({
        id: "00000000-0000-4000-8000-000000000001",
        employeeId: "00000000-0000-4000-8000-000000000002",
        type: "ANNUAL_LEAVE",
        title: "Leave",
        description: "Structural test text",
        status: "PENDING",
        reviewedBy: null,
        createdAt: "2026-07-30T10:00:00Z",
        reviewedAt: null,
      }),
    ).toMatchObject({
      type: "ANNUAL_LEAVE",
      status: "PENDING",
      reviewedBy: null,
    });
    expect(hrRequestOperations).toEqual({
      list: "GET /api/v1/hr/requests",
      approve: "POST /api/v1/hr/requests/{id}/approve",
      reject: "POST /api/v1/hr/requests/{id}/reject",
    });
  });

  it("rejects unknown server enum values", () => {
    expect(() =>
      adaptHrRequest({
        id: "00000000-0000-4000-8000-000000000001",
        employeeId: "00000000-0000-4000-8000-000000000002",
        type: "INVENTED",
        title: "Request",
        description: "Structural test text",
        status: "PENDING",
        reviewedBy: null,
        createdAt: "2026-07-30T10:00:00Z",
        reviewedAt: null,
      }),
    ).toThrow("Invalid type");
  });

  it("guards read and management independently", () => {
    expect(hrRequestAccess(new Set(["hr.request.read"]))).toEqual({
      mayRead: true,
      mayManage: false,
    });
    expect(hrRequestAccess(new Set(["hr.request.manage"]))).toEqual({
      mayRead: false,
      mayManage: true,
    });
  });

  it("keys reads by filters and all five scope identifiers", () => {
    expect(
      hrRequestsQueryKey(scope, {
        employeeId: "00000000-0000-4000-8000-000000000002",
        status: "PENDING",
      }),
    ).toEqual([
      "hr",
      "requests",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "00000000-0000-4000-8000-000000000002",
      "PENDING",
    ]);
    expect(hrRequestsScopePolicy).toMatchObject({
      implementedBackendScope: "company",
      frontendCacheIncludesAllFiveScopes: true,
      backendAuthorizationFinal: true,
      cancelInFlightOnChange: true,
      clearQueriesOnChange: true,
      persistentCache: false,
    });
  });

  it("renders equivalent Arabic and English metadata", () => {
    const { rerender } = render(<HrRequestsPage locale="en" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "HR Requests", level: 1 }),
    ).toBeInTheDocument();
    rerender(<HrRequestsPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", {
        name: "طلبات الموارد البشرية",
        level: 1,
      }),
    ).toBeInTheDocument();
  });

  it("defines responsive, Riyadh-time, bidi, and privacy policies", () => {
    expect(hrRequestsDisplayPolicy).toEqual({
      desktop: "table",
      tablet: "compact-table",
      mobile: "cards",
      equivalentFieldsAndActions: true,
      hoverOnlyBehavior: false,
      identifiers: "bdi",
      timeZone: "Asia/Riyadh",
      money: "not-applicable-no-backend-money-field",
      clientFinancialCalculations: false,
    });
    expect(hrRequestsPrivacyPolicy).toMatchObject({
      titleAndDescriptionSensitive: true,
      filterTextInUrl: false,
      persistentStorage: false,
      persistentQueryCache: false,
      logs: false,
      analytics: false,
      realDataFixturesOrScreenshots: false,
    });
  });

  it.each([
    ["loading", "Loading requests"],
    ["empty", "No HR requests"],
    ["filtered-empty", "No matching requests"],
    ["permission-limited", "Access is unavailable"],
    ["validation", "The request could not be validated"],
    ["conflict", "The request changed on the server"],
    ["stale-version", "The displayed data is stale"],
    ["rate-limited", "Too many requests"],
    ["integration-error", "The service is unavailable"],
    ["offline", "You are offline"],
    ["disabled", "The module is disabled"],
    ["submitting", "Submitting action"],
    ["not-found", "Page unavailable"],
  ] as const)("renders the %s state", (kind, text) => {
    render(<HrRequestsPage locale="en" scope={scope} state={{ kind }} />);
    expect(screen.getByText(text)).toBeInTheDocument();
  });

  it("renders equivalent table/card data and permission-limited actions", async () => {
    const user = userEvent.setup();
    const approved: string[] = [];
    const request = adaptHrRequest({
      id: "00000000-0000-4000-8000-000000000001",
      employeeId: "00000000-0000-4000-8000-000000000002",
      type: "ANNUAL_LEAVE",
      title: "Structural request",
      description: "Synthetic content",
      status: "PENDING",
      reviewedBy: null,
      createdAt: "2026-07-30T10:00:00Z",
      reviewedAt: null,
    });
    const { rerender } = render(
      <HrRequestsPage
        locale="en"
        permissions={new Set(["hr.request.read"])}
        scope={scope}
        state={{ kind: "success", requests: [request] }}
      />,
    );
    expect(screen.queryByRole("button", { name: "Approve" })).toBeNull();
    expect(screen.queryByText("Structural request")).toBeNull();
    expect(screen.getAllByText("Request content restricted")).toHaveLength(2);
    expect(screen.getAllByText(request.id)[0]?.tagName).toBe("BDI");

    rerender(
      <HrRequestsPage
        locale="en"
        onApprove={(id) => approved.push(id)}
        permissions={new Set(["hr.request.read", "hr.request.manage"])}
        scope={scope}
        state={{ kind: "success", requests: [request] }}
      />,
    );
    const approveButton = screen.getAllByRole("button", {
      name: "Approve",
    })[0];
    if (approveButton === undefined) throw new Error("Approve button missing");
    await user.click(approveButton);
    await user.click(screen.getByRole("button", { name: "Confirm" }));
    expect(approved).toEqual([request.id]);
  });

  it("masks list content and defines post-success invalidation", () => {
    expect(maskedHrRequestListTitle("en")).toBe("Request content restricted");
    expect(maskedHrRequestListTitle("ar")).toBe("محتوى الطلب محجوب");
    expect(
      hrRequestInvalidationTargets("00000000-0000-4000-8000-000000000002"),
    ).toEqual([
      ["hr", "requests"],
      ["hr", "employees", "00000000-0000-4000-8000-000000000002"],
      ["hr", "employee-detail", "00000000-0000-4000-8000-000000000002"],
      ["dashboard"],
    ]);
    expect(hrRequestInvalidationPolicy.trigger).toBe(
      "authoritative-mutation-success-only",
    );
  });

  it("keeps extended contracts absent and the route quarantined", () => {
    expect(hrRequestExtendedContract).toEqual({
      assignment: "required-if-in-scope-but-absent",
      reply: "required-if-in-scope-but-absent",
      employeeSelfServiceCreation: "required-if-in-scope-but-absent",
      managementMayImpersonateEmployee: false,
      browserInventedAssignment: false,
      browserInventedConversation: false,
    });
    expect(hrRequestsActivationGate).toMatchObject({
      featureFlag: "hrRequests",
      defaultEnabled: false,
      navigationEntry: false,
      prefetch: false,
      apiActivityWhileDisabled: false,
      functionalScreenWhileDisabled: false,
      requiresBackendContracts: ["IFM-BE-034", "IFM-BE-035"],
      requiresFrozenOpenApi: true,
      requiresExternalSignOffs: true,
    });
  });
});
