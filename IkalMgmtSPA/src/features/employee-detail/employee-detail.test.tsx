import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";
import { Permission } from "@shared/permissions/permission-catalogue";
import { EmployeeDetailPage } from "./EmployeeDetailPage";
import {
  adaptEmployeeAssignments,
  adaptEmployeeAttendance,
  adaptEmployeeDetail,
  adaptEmployeeDocuments,
  adaptEmployeeLifecycle,
  adaptEmployeePayrollSummaries,
  employeeDetailAccess,
  employeeDetailAuditPolicy,
  employeeDetailCacheEvictionPolicy,
  employeeDetailContract,
  employeeDetailPrivacyPolicy,
  employeeDetailQueryKey,
  employeeDetailSectionAccess,
  type EmployeeDetailState,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const legalId = "00000000-0000-4000-8000-000000000002";
const brandId = "00000000-0000-4000-8000-000000000003";
const fileId = "00000000-0000-4000-8000-000000000004";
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

function successState(): Extract<EmployeeDetailState, { kind: "success" }> {
  return {
    kind: "success",
    employee: adaptEmployeeDetail(payload),
    assignments: {
      kind: "success",
      items: adaptEmployeeAssignments([
        {
          id,
          legalEntityId: legalId,
          brandId,
          outletId: null,
          departmentId: null,
          positionTitleEn: "Chef",
          positionTitleAr: "طاهٍ",
          startDate: "2026-01-15",
          endDate: null,
          status: "ACTIVE",
        },
      ]),
    },
    documents: {
      kind: "success",
      items: adaptEmployeeDocuments([
        {
          id,
          employeeId: id,
          fileId,
          type: "IQAMA",
          status: "ACTIVE",
          expiresAt: "2027-01-15",
        },
      ]),
    },
    attendance: {
      kind: "success",
      items: adaptEmployeeAttendance([
        {
          id,
          employeeId: id,
          shiftId: brandId,
          workDate: "2026-08-23",
          effectiveCheckInAt: "2026-08-23T05:00:00Z",
          effectiveCheckOutAt: "2026-08-23T13:00:00Z",
          scheduledStart: "2026-08-23T05:00:00Z",
          scheduledEnd: "2026-08-23T13:00:00Z",
          status: "CLOSED",
          exceptions: [],
        },
      ]),
    },
    hrRequests: {
      kind: "success",
      items: [
        {
          id,
          type: "ANNUAL_LEAVE",
          title: "Leave request",
          status: "PENDING",
          createdAt: "2026-08-23T05:00:00Z" as never,
        },
      ],
    },
    payroll: {
      kind: "success",
      items: adaptEmployeePayrollSummaries([
        {
          id,
          employeeId: id,
          currency: "SAR",
          baseSalary: 5000,
          allowances: "500.0000",
          deductions: 100,
          effectiveFrom: "2026-01-15",
          effectiveTo: null,
          status: "ACTIVE",
        },
      ]),
    },
    lifecycle: {
      kind: "success",
      items: adaptEmployeeLifecycle(
        [
          {
            id,
            employeeId: id,
            status: "ACTIVE",
            activatedAt: "2026-01-15T05:00:00Z",
          },
        ],
        [],
        id,
      ),
    },
  };
}

describe("Employee Detail", () => {
  it("strictly adapts the restricted base and six section projections", () => {
    expect(adaptEmployeeDetail(payload)).toMatchObject({
      maskedPhone: "***0000",
      maskedEmail: "e***@example.invalid",
    });
    expect(adaptEmployeeDetail(payload)).not.toHaveProperty("phone");
    expect(adaptEmployeeAssignments([])).toEqual([]);
    expect(successState().documents).toMatchObject({
      items: [{ fileId, type: "IQAMA", status: "ACTIVE" }],
    });
    expect(successState().payroll).toMatchObject({
      items: [{ baseSalary: "5000", allowances: "500.0000" }],
    });
    expect(successState().attendance).toMatchObject({
      items: [
        {
          workDate: "2026-08-23",
          checkInAt: "2026-08-23T05:00:00Z",
          checkOutAt: "2026-08-23T13:00:00Z",
          status: "CLOSED",
        },
      ],
    });
    expect(() =>
      adaptEmployeeDocuments([
        { id, fileId, type: "UNKNOWN", status: "ACTIVE" },
      ]),
    ).toThrow();
  });

  it("accepts canonical PostgreSQL UUIDs used by the employee seed data", () => {
    expect(
      adaptEmployeeDetail({
        ...payload,
        id: "a212d1dc-e84f-f083-0dd9-afd64cda2f62",
        legalEntityId: "d50c67c2-89f9-bbb9-0055-fd06bbb529ac",
        brandId: "00000000-0000-0000-0000-000000000103",
      }),
    ).toMatchObject({
      id: "a212d1dc-e84f-f083-0dd9-afd64cda2f62",
      legalEntityId: "d50c67c2-89f9-bbb9-0055-fd06bbb529ac",
      brandId: "00000000-0000-0000-0000-000000000103",
    });
  });

  it("derives every section permission independently", () => {
    const permissions = new Set([
      Permission.HrEmployeeSensitiveRead,
      Permission.HrAttendanceManage,
      Permission.HrRequestRead,
      Permission.PayrollSalaryProfileRead,
      Permission.FileSensitiveDownload,
    ]);
    expect(employeeDetailAccess(permissions)).toEqual({ mayLoad: true });
    expect(employeeDetailSectionAccess(permissions)).toEqual({
      assignments: false,
      documents: true,
      documentDownload: true,
      documentRevoke: false,
      attendance: true,
      hrRequests: true,
      payroll: true,
      lifecycle: false,
    });
  });

  it("keys exact scopes, employee, and access signature for eviction", () => {
    expect(employeeDetailQueryKey(scope, id, "session-v2")).toEqual([
      "hr",
      "employee-detail",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      id,
      "session-v2",
    ]);
    expect(employeeDetailCacheEvictionPolicy).toMatchObject({
      routeExit: "cancel-and-clear",
      logout: "cancel-and-clear",
      scopeChange: "cancel-and-clear",
      resourceKeyIncludesSessionPermissionsAndExactScopes: true,
    });
  });

  it("records the signed-download, audit, and concealment boundaries", () => {
    expect(employeeDetailContract).toMatchObject({
      authorizedScope: "exact-legal-entity-or-brand",
      concealedNotFound: true,
      subordinateReadsAfterBaseAuthorizationOnly: true,
      separatelyPermissionedSections: true,
    });
    expect(employeeDetailAuditPolicy).toMatchObject({
      employeeDocumentDownloadEvent: "file.sensitive.downloaded",
      employeeDocumentRevokeEvent: "hr.employee.document.revoked",
      signedGrantConsumedImmediately: true,
      visibleServerAuditAcknowledgement: true,
    });
    expect(employeeDetailPrivacyPolicy).toMatchObject({
      persistentCacheAllowed: false,
      browserStorageAllowed: false,
      signedUrlsAllowed: false,
      signedUrlsMayBeConsumedEphemerally: true,
    });
  });

  it("omits independently denied sections instead of treating them as empty", () => {
    const state = successState();
    render(
      <EmployeeDetailPage
        employeeId={id}
        locale="en"
        scope={scope}
        state={{
          ...state,
          assignments: { kind: "permission-limited" },
          payroll: { kind: "permission-limited" },
          lifecycle: { kind: "permission-limited" },
        }}
      />,
    );
    expect(
      screen.queryByRole("heading", { name: "Assignments" }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole("heading", { name: "Payroll summary" }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Documents" })).toBeVisible();
    expect(screen.getByRole("heading", { name: "Attendance" })).toBeVisible();
    expect(screen.getByRole("heading", { name: "HR requests" })).toBeVisible();
  });

  it("invokes signed download and revoke separately and shows server audit acknowledgement", async () => {
    const onDownload = vi.fn().mockResolvedValue(undefined);
    const onRevoke = vi.fn().mockResolvedValue(undefined);
    const { rerender } = render(
      <MemoryRouter>
        <EmployeeDetailPage
          canDownloadDocuments
          canRevokeDocuments
          employeeId={id}
          locale="en"
          scope={scope}
          state={successState()}
          onDownloadDocument={onDownload}
          onRevokeDocument={onRevoke}
        />
      </MemoryRouter>,
    );
    fireEvent.click(screen.getByRole("button", { name: "Secure download" }));
    fireEvent.click(screen.getByRole("button", { name: "Revoke document" }));
    await waitFor(() => {
      expect(onDownload).toHaveBeenCalledWith(fileId);
      expect(onRevoke).toHaveBeenCalledWith(id);
    });
    rerender(
      <MemoryRouter>
        <EmployeeDetailPage
          auditAcknowledgement="download"
          employeeId={id}
          locale="en"
          scope={scope}
          state={successState()}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText(/server recorded the audit event/u)).toBeVisible();
  });

  it("conceals all payloads outside success", () => {
    render(
      <EmployeeDetailPage
        employeeId={id}
        locale="en"
        scope={scope}
        state={{ kind: "not-found" }}
      />,
    );
    expect(screen.queryByText(payload.fullNameEn)).not.toBeInTheDocument();
    expect(screen.queryByText(payload.email)).not.toBeInTheDocument();
    expect(screen.getByRole("alert")).toHaveTextContent("Page unavailable");
  });

  it.each([
    ["loading", "Loading employee", "status", "true"],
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
    if (busy !== null) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
