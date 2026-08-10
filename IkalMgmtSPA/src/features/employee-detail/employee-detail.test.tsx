import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import { EmployeeDetailPage } from "./EmployeeDetailPage";
import {
  adaptEmployeeDetail,
  employeeDetailAccess,
  employeeDetailContract,
  employeeDetailDisplayPolicy,
  employeeDetailSections,
  employeeDetailActionPolicy,
  employeeDetailActions,
  employeeDetailAuditPolicy,
  employeeDetailPrivacyPolicy,
  employeeDetailQueryKey,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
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
  id,
  legalEntityId: legalId,
  brandId,
  employeeNumber: "EMP-001",
  fullNameEn: "Test Employee",
  fullNameAr: "موظف اختبار",
  phone: "+966500000000",
  email: "employee@example.invalid",
  hireDate: "2026-01-15",
  status: "ACTIVE",
};

describe("Employee Detail foundation", () => {
  it("strictly adapts the restricted backend projection", () => {
    expect(adaptEmployeeDetail(payload)).toEqual({
      id,
      legalEntityId: legalId,
      brandId,
      employeeNumber: "EMP-001",
      fullNameEn: "Test Employee",
      fullNameAr: "موظف اختبار",
      maskedPhone: "***0000",
      maskedEmail: "e***@example.invalid",
      hireDate: "2026-01-15",
      status: "ACTIVE",
    });
    expect(
      adaptEmployeeDetail({ ...payload, email: null, brandId: null }),
    ).toMatchObject({ maskedEmail: null, brandId: null });
    expect(() =>
      adaptEmployeeDetail({ ...payload, status: "UNKNOWN" }),
    ).toThrow();
  });

  it("requires exact sensitive-read permission", () => {
    expect(
      employeeDetailAccess(new Set(["hr.employee.sensitive.read"])),
    ).toEqual({ mayLoad: true });
    expect(employeeDetailAccess(new Set(["hr.employee.read"]))).toEqual({
      mayLoad: false,
    });
  });

  it("keys all five scopes and employee ID", () => {
    expect(employeeDetailQueryKey(scope, id)).toEqual([
      "hr",
      "employee-detail",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      id,
    ]);
  });

  it("records audited scope and privacy boundaries", () => {
    expect(employeeDetailContract).toMatchObject({
      permission: "hr.employee.sensitive.read",
      authorizedScope: "legal-entity-or-brand",
      concealedNotFound: true,
      sensitiveReadServerAudited: true,
      documentHttpContract: false,
      explicitRevealContract: false,
    });
    expect(employeeDetailSections).toMatchObject({
      identity: "base-detail",
      contact: "base-detail-masked",
      documents: "http-contract-required",
      auditTrail: "contract-required",
    });
    expect(employeeDetailActionPolicy).toMatchObject({
      editPermission: "hr.employee.sensitive.update",
      editRouteAvailable: false,
      hirePermission: null,
      terminationPermission: null,
    });
    expect(employeeDetailPrivacyPolicy).toMatchObject({
      persistentCacheAllowed: false,
      prefetchAllowed: false,
      browserStorageAllowed: false,
      opaqueEmployeeIdOnlyInUrl: true,
      contactAllowedInUrl: false,
      contactAllowedInTelemetryOrSupportBreadcrumbs: false,
      screenshotsMayContainRealEmployeeData: false,
    });
    expect(employeeDetailDisplayPolicy).toEqual({
      directionSource: "locale-and-backend-meta",
      bilingualNames: true,
      bidiIsolation: true,
      hireDateIsDateOnly: true,
      timeZone: "Asia/Riyadh",
      timeZoneConversionAppliedToHireDate: false,
      currency: "not-applicable-no-money-field",
    });
  });

  it("removes raw contact and fails unsupported actions closed", () => {
    const employee = adaptEmployeeDetail(payload);
    expect(employee).not.toHaveProperty("phone");
    expect(employee).not.toHaveProperty("email");
    expect(
      employeeDetailActions(
        new Set(["hr.employee.sensitive.update", "hr.employee.manage"]),
      ),
    ).toEqual({ mayEdit: false, mayHire: false, mayTerminate: false });
  });

  it("records server audit evidence without duplicating sensitive values", () => {
    expect(employeeDetailAuditPolicy).toEqual({
      profileReadEvent: "hr.employee.sensitive_data.read",
      profileReadEvidence: "server-recorded-after-authorization",
      profileAuditIncludesSensitiveValues: false,
      employeeDocumentDownloadEvent: "file.sensitive.downloaded",
      employeeDocumentPurpose: "EMPLOYEE_DOCUMENT",
      documentAuditIncludesMetadataOrContent: false,
      documentDownloadAuditedAfterAuthorizationAndScan: true,
      frontendIsAuditAuthority: false,
      documentDownloadFrontendReachable: false,
      blocker: "IFM-BE-029",
    });
  });

  it("does not render sensitive payloads outside success", () => {
    render(
      <EmployeeDetailPage
        employeeId={id}
        locale="en"
        scope={scope}
        state={{ kind: "permission-limited" }}
      />,
    );
    expect(screen.queryByText(payload.phone)).not.toBeInTheDocument();
    expect(screen.queryByText(payload.email)).not.toBeInTheDocument();
    expect(screen.queryByText(payload.fullNameEn)).not.toBeInTheDocument();
  });

  it("renders equivalent bilingual sensitive detail", () => {
    const employee = adaptEmployeeDetail(payload);
    const { rerender } = render(
      <EmployeeDetailPage
        employeeId={id}
        locale="en"
        scope={scope}
        state={{ kind: "success", employee }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Employee detail" }),
    ).toBeVisible();
    expect(screen.getByText("e***@example.invalid").tagName).toBe("BDI");
    expect(screen.queryByText(payload.phone)).not.toBeInTheDocument();
    expect(screen.getByText(/Documents, HR requests/u)).toBeVisible();
    rerender(
      <EmployeeDetailPage
        employeeId={id}
        locale="ar"
        scope={scope}
        state={{ kind: "success", employee }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "تفاصيل الموظف" }),
    ).toBeVisible();
  });

  it.each([
    ["loading", "Loading employee", "status", "true"],
    ["empty", "No employee detail", "status", null],
    ["filtered-empty", "No matching employee", "status", null],
    ["permission-limited", "Employee access is unavailable", "status", null],
    ["validation", "Employee validation failed", "alert", null],
    ["conflict", "Employee changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "HR service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Employee Detail is unavailable", "status", null],
    ["submitting", "Updating employee", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders %s accessibly", (kind, label, role, busy) => {
    render(
      <EmployeeDetailPage
        employeeId={id}
        locale="en"
        scope={scope}
        state={{ kind }}
      />,
    );
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(label);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
