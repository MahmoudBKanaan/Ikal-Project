import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { EmployeeListPage } from "./EmployeeListPage";
import { employeeDetailPath, employeeListActions } from "./action-policy";
import {
  adaptEmployeeListItem,
  employeeListAccess,
  employeeListContract,
  employeeListDisplayPolicy,
  employeeListPrivacyPolicy,
  employeeListProjection,
  employeeListPaginationPolicy,
  employeeListQueryKey,
  validateEmployeeListFilters,
} from "./model";

const employeeId = "00000000-0000-4000-8000-000000000001";
const legalId = "00000000-0000-4000-8000-000000000002";
const brandId = "00000000-0000-4000-8000-000000000003";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const payload = {
  id: employeeId,
  legalEntityId: legalId,
  brandId,
  employeeNumber: "EMP-AR-001",
  fullNameEn: "Test Employee",
  fullNameAr: "موظف اختبار",
  hireDate: "2026-01-15",
  status: "ACTIVE",
};

describe("Employee List foundation", () => {
  it("strictly adapts the privacy-minimal backend summary", () => {
    expect(adaptEmployeeListItem(payload)).toEqual(payload);
    expect(() =>
      adaptEmployeeListItem({ ...payload, status: "UNKNOWN" }),
    ).toThrow();
  });

  it("requires the exact read permission", () => {
    expect(employeeListAccess(new Set(["hr.employee.read"]))).toEqual({
      mayLoad: true,
    });
    expect(employeeListAccess(new Set(["hr.employee.manage"]))).toEqual({
      mayLoad: false,
    });
  });

  it("keys every scope dimension and supported filter", () => {
    expect(
      employeeListQueryKey(scope, {
        legalEntityId: legalId,
        brandId,
        status: "ACTIVE",
        query: "موظف",
      }),
    ).toEqual([
      "hr",
      "employees",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      legalId,
      brandId,
      "ACTIVE",
      "موظف",
    ]);
  });

  it("records backend and privacy boundaries", () => {
    expect(employeeListContract).toMatchObject({
      serverPagination: false,
      contactPiiReturned: false,
      authorizationScope: "ikal-company",
      outletProjection: false,
      documentExpiryIndicators: false,
      sensitiveTextSearchUrlSafe: false,
    });
    expect(employeeListPrivacyPolicy.persistentCacheAllowed).toBe(false);
    expect(employeeListPrivacyPolicy.employeeSearchTextAllowedInUrl).toBe(
      false,
    );
    expect(employeeListPrivacyPolicy.browserStorageAllowed).toBe(false);
    expect(employeeListProjection.restrictedOrExcluded).toContain("salary");
    expect(employeeListProjection.restrictedOrExcluded).toContain("documents");
    expect(employeeListPaginationPolicy).toEqual({
      backendIsPaginated: false,
      clientPaginationMayClaimAuthority: false,
      backendTicket: "IFM-BE-028",
      activationRequiresBoundedResults: true,
    });
    expect(employeeListDisplayPolicy).toMatchObject({
      hireDateIsDateOnly: true,
      timeZoneConversionAppliedToHireDate: false,
      currency: "not-applicable",
    });
  });

  it("fails detail and add actions closed by exact permission and route", () => {
    expect(
      employeeListActions({
        permissions: new Set([
          "hr.employee.sensitive.read",
          "hr.employee.manage",
        ]),
        employeeDetailRouteEnabled: false,
        employeeFormRouteEnabled: false,
      }),
    ).toEqual({ mayOpenDetail: false, mayAddEmployee: false });
    expect(
      employeeListActions({
        permissions: new Set(["hr.employee.sensitive.read"]),
        employeeDetailRouteEnabled: true,
        employeeFormRouteEnabled: true,
      }),
    ).toEqual({ mayOpenDetail: true, mayAddEmployee: false });
    expect(
      employeeListActions({
        permissions: new Set(["hr.employee.manage"]),
        employeeDetailRouteEnabled: true,
        employeeFormRouteEnabled: true,
      }),
    ).toEqual({ mayOpenDetail: false, mayAddEmployee: true });
    expect(employeeDetailPath(employeeId)).toBe(`/hr/employees/${employeeId}`);
    expect(() => employeeDetailPath("not-an-id")).toThrow();
  });

  it("validates filters without serializing sensitive search text", () => {
    expect(
      validateEmployeeListFilters({
        legalEntityId: legalId,
        brandId,
        status: "ON_LEAVE",
        query: "  موظف اختبار  ",
      }),
    ).toEqual({
      legalEntityId: legalId,
      brandId,
      status: "ON_LEAVE",
      query: "موظف اختبار",
    });
    expect(() =>
      validateEmployeeListFilters({
        legalEntityId: legalId,
        brandId,
        status: "ACTIVE",
        query: "x".repeat(201),
      }),
    ).toThrow();
  });

  it("renders equivalent bilingual employee information", () => {
    const employee = adaptEmployeeListItem(payload);
    const { rerender } = render(
      <EmployeeListPage
        locale="en"
        scope={scope}
        state={{ kind: "success", employees: [employee] }}
      />,
    );
    expect(screen.getByRole("heading", { name: "Employees" })).toBeVisible();
    expect(screen.getByText("Test Employee")).toBeVisible();
    expect(screen.getByText("موظف اختبار")).toBeVisible();
    expect(screen.getByRole("searchbox")).toHaveAttribute(
      "autocomplete",
      "off",
    );
    expect(screen.getByText(/Outlet and document-expiry/u)).toBeVisible();
    expect(screen.getByRole("note")).toHaveTextContent(
      "Contact, identity, salary, and document fields are restricted",
    );
    expect(
      screen.queryByRole("link", { name: /detail/iu }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: /add employee/iu }),
    ).not.toBeInTheDocument();
    rerender(
      <EmployeeListPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", employees: [employee] }}
      />,
    );
    expect(screen.getByRole("heading", { name: "الموظفون" })).toBeVisible();
  });

  it.each([
    ["loading", "Loading employees", "status", "true"],
    ["empty", "No employees", "status", null],
    ["filtered-empty", "No matching employees", "status", null],
    ["permission-limited", "Employee access is unavailable", "status", null],
    ["validation", "Employee filter validation failed", "alert", null],
    ["conflict", "Employees changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "HR service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Employee List is unavailable", "status", null],
    ["submitting", "Updating employees", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders %s accessibly", (kind, label, role, busy) => {
    render(<EmployeeListPage locale="en" scope={scope} state={{ kind }} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(label);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
