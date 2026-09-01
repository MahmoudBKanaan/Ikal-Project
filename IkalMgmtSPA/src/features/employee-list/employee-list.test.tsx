import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { EmployeeListPage } from "./EmployeeListPage";
import { employeeDetailPath, employeeListActions } from "./action-policy";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptEmployeeListPage,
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
const departmentId = "00000000-0000-4000-8000-000000000004";
const outletId = "00000000-0000-4000-8000-000000000005";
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
  departmentId,
  brandId,
  outletId,
  employeeNumber: "EMP-AR-001",
  fullNameEn: "Test Employee",
  fullNameAr: "موظف اختبار",
  hireDate: "2026-01-15",
  status: "ACTIVE",
  documentExpiryIndicator: "EXPIRED",
  nearestDocumentExpiryDate: "2026-08-01",
};

const page = {
  employees: [adaptEmployeeListItem(payload)],
  page: 1,
  size: 10,
  totalElements: 21,
  totalPages: 3,
  hasNext: true,
  hasPrevious: true,
} as const;

describe("Employee List foundation", () => {
  it("strictly adapts the privacy-minimal backend summary", () => {
    expect(adaptEmployeeListItem(payload)).toEqual(payload);
    expect(
      adaptEmployeeListItem({
        ...payload,
        id: "a212d1dc-e84f-f083-0dd9-afd64cda2f62",
      }).id,
    ).toBe("a212d1dc-e84f-f083-0dd9-afd64cda2f62");
    expect(() =>
      adaptEmployeeListItem({ ...payload, status: "UNKNOWN" }),
    ).toThrow();
  });

  it("strictly adapts bounded server pagination metadata", () => {
    expect(
      adaptEmployeeListPage({
        content: [payload],
        page: 1,
        size: 10,
        totalElements: 21,
        totalPages: 3,
        hasNext: true,
        hasPrevious: true,
      }),
    ).toEqual(page);
    expect(() =>
      adaptEmployeeListPage({
        content: [],
        page: 0,
        size: 101,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      }),
    ).toThrow();
  });

  it("requires the exact read permission", () => {
    expect(employeeListAccess(new Set([Permission.HrEmployeeRead]))).toEqual({
      mayLoad: true,
    });
    expect(employeeListAccess(new Set([Permission.HrEmployeeManage]))).toEqual({
      mayLoad: false,
    });
  });

  it("keys every scope dimension and supported filter", () => {
    expect(
      employeeListQueryKey(scope, {
        legalEntityId: legalId,
        departmentId,
        brandId,
        outletId,
        status: "ACTIVE",
        documentExpiry: "EXPIRED",
        query: "موظف",
        page: 2,
        size: 50,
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
      departmentId,
      brandId,
      outletId,
      "ACTIVE",
      "EXPIRED",
      "موظف",
      2,
      50,
    ]);
  });

  it("records backend and privacy boundaries", () => {
    expect(employeeListContract).toMatchObject({
      serverPagination: true,
      contactPiiReturned: false,
      authorizationScope: "exact-assigned-scope-sets",
      departmentProjection: true,
      outletProjection: true,
      documentExpiryIndicators: true,
      sensitiveTextSearchUrlSafe: false,
    });
    expect(employeeListPrivacyPolicy.persistentCacheAllowed).toBe(false);
    expect(
      employeeListPrivacyPolicy.employeeSearchTextAllowedInBrowserRouteUrl,
    ).toBe(false);
    expect(
      employeeListPrivacyPolicy.employeeSearchTextSentOnlyToCanonicalApiQuery,
    ).toBe(true);
    expect(employeeListPrivacyPolicy.browserStorageAllowed).toBe(false);
    expect(employeeListProjection.restrictedOrExcluded).toContain("salary");
    expect(employeeListProjection.restrictedOrExcluded).toContain("documents");
    expect(employeeListProjection.included).toContain(
      "documentExpiryIndicator",
    );
    expect(employeeListPaginationPolicy).toEqual({
      backendIsPaginated: true,
      clientPaginationMayClaimAuthority: false,
      maximumPageSize: 100,
      defaultPageSize: 20,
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
          Permission.HrEmployeeSensitiveRead,
          Permission.HrEmployeeManage,
        ]),
        employeeDetailRouteEnabled: false,
        employeeFormRouteEnabled: false,
      }),
    ).toEqual({ mayOpenDetail: false, mayAddEmployee: false });
    expect(
      employeeListActions({
        permissions: new Set([Permission.HrEmployeeSensitiveRead]),
        employeeDetailRouteEnabled: true,
        employeeFormRouteEnabled: true,
      }),
    ).toEqual({ mayOpenDetail: true, mayAddEmployee: false });
    expect(
      employeeListActions({
        permissions: new Set([Permission.HrEmployeeManage]),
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
        departmentId,
        brandId,
        outletId,
        status: "ON_LEAVE",
        documentExpiry: "EXPIRING_SOON",
        query: "  موظف اختبار  ",
        page: 1,
        size: 10,
      }),
    ).toEqual({
      legalEntityId: legalId,
      departmentId,
      brandId,
      outletId,
      status: "ON_LEAVE",
      documentExpiry: "EXPIRING_SOON",
      query: "موظف اختبار",
      page: 1,
      size: 10,
    });
    expect(() =>
      validateEmployeeListFilters({
        legalEntityId: legalId,
        departmentId,
        brandId,
        outletId,
        status: "ACTIVE",
        documentExpiry: null,
        query: "x".repeat(201),
        page: 0,
        size: 20,
      }),
    ).toThrow();
  });

  it("renders equivalent bilingual employee information", () => {
    const { rerender } = render(
      <EmployeeListPage
        locale="en"
        scope={scope}
        state={{ kind: "success", page }}
      />,
    );
    expect(screen.getByRole("heading", { name: "Employees" })).toBeVisible();
    expect(screen.getByText("Test Employee")).toBeVisible();
    expect(screen.getByText("موظف اختبار")).toBeVisible();
    expect(screen.queryByRole("searchbox")).not.toBeInTheDocument();
    const filterButton = screen.getByRole("button", { name: "Filters" });
    expect(filterButton).toHaveAttribute("aria-expanded", "false");
    fireEvent.click(filterButton);
    expect(filterButton).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByRole("searchbox")).toHaveAttribute(
      "autocomplete",
      "off",
    );
    expect(
      screen.getByRole("combobox", { name: "Legal entity" }),
    ).toBeVisible();
    expect(screen.getByRole("combobox", { name: "Department" })).toBeVisible();
    expect(screen.getByRole("combobox", { name: "Brand" })).toBeVisible();
    expect(screen.getByRole("combobox", { name: "Outlet" })).toBeVisible();
    expect(screen.getByText("Expired document")).toBeVisible();
    expect(screen.getByText("Server total: 21")).toBeVisible();
    expect(screen.getByRole("button", { name: "Previous page" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "Next page" })).toBeEnabled();
    expect(screen.getByRole("note")).toHaveTextContent(
      "Contact, identity, salary, and document contents are restricted",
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
        state={{ kind: "success", page }}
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
