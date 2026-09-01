import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  requestAndOpenDownload,
  type SignedDownloadGrant,
} from "@shared/files/download";
import { adaptHrRequestList } from "@features/hr-requests/model";
import {
  adaptEmployeeAssignments,
  adaptEmployeeAttendance,
  adaptEmployeeDetail,
  adaptEmployeeDocuments,
  adaptEmployeeLifecycle,
  adaptEmployeePayrollSummaries,
  type EmployeeAssignmentViewModel,
  type EmployeeHrRequestViewModel,
} from "./model";

export async function loadEmployeeDetail(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.detail",
      path: generatedOperationPath("getEmployee", { path: { id: employeeId } }),
      locale,
      parseData: adaptEmployeeDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadEmployeeDocuments(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.documents",
      path: generatedOperationPath("listEmployeeDocuments", {
        path: { employeeId },
      }),
      locale,
      parseData: (value) => adaptEmployeeDocuments(collectionContent(value)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadEmployeeAssignments(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.assignments",
      path: generatedOperationPath("listEmployeeAssignments", {
        path: { id: employeeId },
      }),
      locale,
      parseData: (value) => adaptEmployeeAssignments(collectionContent(value)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadEmployeeAttendance(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.attendance",
      path: generatedOperationPath("getEmployeeAttendance", {
        path: { employeeId },
      }),
      locale,
      parseData: (value) => adaptEmployeeAttendance(collectionContent(value)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadEmployeePayrollSummary(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.payroll-summary",
      path: generatedOperationPath("employeeSalaryProfiles", {
        path: { id: employeeId },
      }),
      locale,
      parseData: (value) =>
        adaptEmployeePayrollSummaries(collectionContent(value)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadEmployeeHrRequests(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
): Promise<readonly EmployeeHrRequestViewModel[]> {
  const query = new URLSearchParams({ employeeId });
  return (
    await apiRequest({
      operationKey: "hr.employees.hr-requests",
      path: generatedOperationPath("searchHRRequests", { query }),
      locale,
      parseData: (value) => {
        const requests = adaptHrRequestList(collectionContent(value));
        return requests.map((request) =>
          Object.freeze({
            id: request.id,
            type: request.type,
            title: request.title,
            status: request.status,
            createdAt: request.createdAt,
          }),
        );
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadEmployeeLifecycle(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.lifecycle",
      path: generatedOperationPath("getEmployeeLifecycle", {
        path: { employeeId },
      }),
      locale,
      parseData: (value) => {
        if (typeof value !== "object" || value === null || Array.isArray(value))
          throw new Error("Invalid employee lifecycle");
        const data = value as Record<string, unknown>;
        return adaptEmployeeLifecycle(
          data["onboarding"],
          data["terminations"],
          employeeId,
        );
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function revokeEmployeeDocument(
  locale: ApiLocale,
  documentId: string,
) {
  return apiRequest({
    operationKey: "hr.employees.documents.revoke",
    path: generatedOperationPath("revokeEmployeeDocument", {
      path: { id: documentId },
    }),
    locale,
    method: "POST",
    parseData: (value) => value,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function downloadEmployeeDocument(
  locale: ApiLocale,
  fileId: string,
  openDownload: (url: string) => void,
) {
  await requestAndOpenDownload(fileId, {
    requestSignedDownload: (id) => requestEmployeeDocumentDownload(locale, id),
    openDownload,
  });
}

export async function updateEmployeeAssignment(
  locale: ApiLocale,
  assignment: EmployeeAssignmentViewModel,
) {
  return apiRequest({
    operationKey: "hr.employees.assignments.update",
    path: generatedOperationPath("updateEmployeeAssignment", {
      path: { id: assignment.id },
    }),
    locale,
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      legalEntityId: assignment.legalEntityId,
      brandId: assignment.brandId,
      outletId: assignment.outletId,
      departmentId: assignment.departmentId,
      positionTitleEn: assignment.positionTitleEn,
      positionTitleAr: assignment.positionTitleAr,
      startDate: assignment.startDate,
      endDate: assignment.endDate,
    }),
    parseData: (value) => value,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

async function requestEmployeeDocumentDownload(
  locale: ApiLocale,
  fileId: string,
): Promise<SignedDownloadGrant> {
  return (
    await apiRequest({
      operationKey: "hr.employees.documents.download",
      path: generatedOperationPath("createFileDownloadUrl", {
        path: { id: fileId },
      }),
      locale,
      method: "POST",
      parseData: adaptEmployeeDocumentDownloadGrant,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}

export function adaptEmployeeDocumentDownloadGrant(
  value: unknown,
): SignedDownloadGrant {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new Error("Invalid signed download grant");
  const data = value as Record<string, unknown>;
  if (
    typeof data["downloadUrl"] !== "string" ||
    typeof data["expiresAt"] !== "string"
  )
    throw new Error("Invalid signed download grant");
  const url = new URL(data["downloadUrl"]);
  if (url.protocol !== "https:" && url.protocol !== "http:")
    throw new Error("Invalid signed download scheme");
  if (!Number.isFinite(Date.parse(data["expiresAt"])))
    throw new Error("Invalid signed download expiry");
  return Object.freeze({
    downloadUrl: url.toString(),
    expiresAt: data["expiresAt"],
  });
}
