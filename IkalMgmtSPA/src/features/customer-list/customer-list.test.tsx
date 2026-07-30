import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { CustomerListPage } from "./CustomerListPage";
import {
  adaptCustomerListPage,
  customerDirectoryPolicy,
  customerExportPolicy,
  customerListAccess,
  customerListPermissions,
  customerListPrivacyPolicy,
  customerListQueryKey,
  mayLinkCustomerDetail,
  mayStartCustomerExport,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

const payload = {
  content: [
    {
      id: "00000000-0000-4000-8000-000000000001",
      fullName: "عميل تجريبي",
      phone: "******1234",
      email: null,
      status: "ACTIVE",
      createdAt: "2026-07-30T10:00:00Z",
    },
  ],
  page: 0,
  size: 20,
  totalElements: 1,
  totalPages: 1,
};

describe("Customer List verified projection", () => {
  it("adapts the backend DTO into a page-specific immutable view model", () => {
    const page = adaptCustomerListPage(payload);
    expect(page.customers[0]).toEqual({
      id: "00000000-0000-4000-8000-000000000001",
      fullName: "عميل تجريبي",
      maskedPhone: "******1234",
      email: null,
      status: "ACTIVE",
      createdAt: "2026-07-30T10:00:00Z",
    });
    expect(Object.isFrozen(page.customers[0])).toBe(true);
  });

  it("rejects malformed backend projections", () => {
    expect(() =>
      adaptCustomerListPage({ ...payload, content: [{ id: 1 }] }),
    ).toThrow(TypeError);
    expect(() =>
      adaptCustomerListPage({
        ...payload,
        content: [{ ...payload.content[0], createdAt: "not-an-instant" }],
      }),
    ).toThrow("Expected an ISO-8601 UTC instant");
  });

  it("separates read and export permissions", () => {
    expect(customerListPermissions).toEqual({
      read: "customer.read",
      export: "crm.customer.export",
    });
    expect(customerListAccess(new Set(["customer.read"]))).toEqual({
      mayLoad: true,
      mayExport: false,
    });
    expect(
      customerListAccess(new Set(["customer.read", "crm.customer.export"])),
    ).toEqual({ mayLoad: true, mayExport: true });
  });

  it("keys reads by every scope and server-supported filter", () => {
    expect(
      customerListQueryKey(scope, {
        query: "بحث",
        status: "ACTIVE",
        page: 0,
        size: 20,
      }),
    ).toEqual([
      "customers",
      "list",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "بحث",
      "ACTIVE",
      0,
      20,
    ]);
  });

  it("renders equivalent card content in English and Arabic", () => {
    const page = adaptCustomerListPage(payload);
    const { rerender } = render(
      <CustomerListPage
        locale="en"
        scope={scope}
        state={{ kind: "success", page, canExport: false }}
      />,
    );
    expect(screen.getByRole("heading", { name: "Customers" })).toBeVisible();
    expect(screen.getByText("******1234")).toBeVisible();
    expect(screen.getByText(/Registered:/u)).toHaveAttribute(
      "datetime",
      "2026-07-30T10:00:00Z",
    );
    expect(screen.queryByRole("button", { name: "Export" })).toBeNull();
    rerender(
      <CustomerListPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", page, canExport: true }}
      />,
    );
    expect(screen.getByRole("heading", { name: "العملاء" })).toBeVisible();
    expect(screen.getByRole("button", { name: "تصدير" })).toBeVisible();
  });

  it("prohibits persistent or observable customer payload storage", () => {
    expect(customerListPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      contactValuesAllowedInUrl: false,
      customerPayloadsAllowedInLogsOrAnalytics: false,
      clearOnLogoutOrScopeChange: true,
    });
  });

  it("requires bounded server pagination and privacy-minimal rows", () => {
    expect(customerDirectoryPolicy).toEqual({
      serverPaginationRequired: true,
      loadAllCustomersAllowed: false,
      detailFieldsAllowedInRows: false,
      clientCalculatedOrderMetricsAllowed: false,
      clientCalculatedComplaintFlagAllowed: false,
    });
  });

  it("fails export closed without permission, approved policy, and confirmation", () => {
    expect(customerExportPolicy).toEqual({
      permission: "crm.customer.export",
      confirmationRequired: true,
      progressRequired: true,
      serverFilenameRequired: true,
      auditNoticeRequired: true,
      objectUrlMustBeRevoked: true,
      persistentDownloadUrlAllowed: false,
    });
    expect(
      mayStartCustomerExport({
        effectivePermissions: new Set(["crm.customer.export"]),
        exportPolicyApproved: false,
        confirmed: true,
      }),
    ).toBe(false);
    expect(
      mayStartCustomerExport({
        effectivePermissions: new Set(["crm.customer.export"]),
        exportPolicyApproved: true,
        confirmed: true,
      }),
    ).toBe(true);
  });

  it("does not expose a detail link until its route and permission exist", () => {
    expect(
      mayLinkCustomerDetail({
        effectivePermissions: new Set(["customer.read"]),
        detailRouteAvailable: false,
      }),
    ).toBe(false);
    expect(
      mayLinkCustomerDetail({
        effectivePermissions: new Set(["customer.read"]),
        detailRouteAvailable: true,
      }),
    ).toBe(true);
  });

  it.each([
    "loading",
    "empty",
    "filtered-empty",
    "permission-limited",
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "disabled",
    "submitting",
  ] as const)("renders the %s state", (kind) => {
    render(<CustomerListPage locale="en" scope={scope} state={{ kind }} />);
    expect(
      screen.getByRole(
        kind === "validation" || kind === "integration-error"
          ? "alert"
          : "status",
      ),
    ).toBeVisible();
  });
});
