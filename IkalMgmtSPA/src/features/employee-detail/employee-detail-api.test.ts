import { beforeEach, describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import {
  adaptEmployeeDocumentDownloadGrant,
  downloadEmployeeDocument,
  loadEmployeeAssignments,
  loadEmployeeAttendance,
  loadEmployeeDocuments,
  loadEmployeeHrRequests,
  loadEmployeeLifecycle,
  loadEmployeePayrollSummary,
} from "./api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);
const employeeId = "00000000-0000-4000-8000-000000000041";
const fileId = "00000000-0000-4000-8000-000000000042";
const meta = {
  requestId: "request",
  timestamp: "2026-08-29T10:00:00Z",
  locale: "en" as const,
  direction: "LTR" as const,
};

describe("Employee detail section API", () => {
  beforeEach(() => request.mockReset());

  it("normalizes paginated management responses for every list section", async () => {
    request.mockResolvedValue({
      success: true,
      data: [],
      error: null,
      meta,
    });

    await expect(
      Promise.all([
        loadEmployeeAssignments("en", employeeId),
        loadEmployeeDocuments("en", employeeId),
        loadEmployeeAttendance("en", employeeId),
        loadEmployeeHrRequests("en", employeeId),
        loadEmployeePayrollSummary("en", employeeId),
      ]),
    ).resolves.toEqual([[], [], [], [], []]);

    expect(request).toHaveBeenCalledTimes(5);
    const backendPage = {
      content: [],
      page: 0,
      size: 20,
      totalElements: 0,
      totalPages: 0,
      first: true,
      last: true,
      empty: true,
      hasNext: false,
      hasPrevious: false,
    };
    for (const [options] of request.mock.calls) {
      expect(options.parseData(backendPage)).toEqual([]);
      expect(options.parseData([])).toEqual([]);
    }
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.assignments",
        path: generatedOperationPath("listEmployeeAssignments", {
          path: { id: employeeId },
        }),
        retryMode: "safe-read",
      }),
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.documents",
        path: generatedOperationPath("listEmployeeDocuments", {
          path: { employeeId },
        }),
        retryMode: "safe-read",
      }),
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.attendance",
        path: generatedOperationPath("getEmployeeAttendance", {
          path: { employeeId },
        }),
        retryMode: "safe-read",
      }),
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.hr-requests",
        path: generatedOperationPath("searchHRRequests", {
          query: new URLSearchParams({ employeeId }),
        }),
        retryMode: "safe-read",
      }),
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.payroll-summary",
        path: generatedOperationPath("employeeSalaryProfiles", {
          path: { id: employeeId },
        }),
        retryMode: "safe-read",
      }),
    );

    const hrRequestOptions = request.mock.calls
      .map(([options]) => options)
      .find((options) => options.operationKey === "hr.employees.hr-requests");
    expect(
      hrRequestOptions?.parseData({
        content: [
          {
            id: "549fbe85-b3bc-561b-20d4-b7d28caaf304",
            employeeId: "0cddf5e0-9a37-e279-71f8-3bf616bf06f9",
            type: "DOCUMENT_REQUEST",
            title: "Document request",
            description: "Employee document request",
            status: "PENDING",
            reviewedBy: null,
            createdAt: "2026-07-29T21:31:41Z",
            reviewedAt: null,
          },
        ],
      }),
    ).toEqual([
      expect.objectContaining({
        id: "549fbe85-b3bc-561b-20d4-b7d28caaf304",
        type: "DOCUMENT_REQUEST",
        status: "PENDING",
      }),
    ]);
  });

  it("consumes a fresh signed employee-document grant without returning it", async () => {
    const signedUrl = "https://files.example.invalid/private?signature=secret";
    request.mockResolvedValue({
      data: adaptEmployeeDocumentDownloadGrant({
        downloadUrl: signedUrl,
        expiresAt: "2999-08-23T10:00:00Z",
      }),
    } as never);
    const openDownload = vi.fn();

    await expect(
      downloadEmployeeDocument("en", fileId, openDownload),
    ).resolves.toBeUndefined();

    expect(openDownload).toHaveBeenCalledOnce();
    expect(openDownload).toHaveBeenCalledWith(signedUrl);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.documents.download",
        method: "POST",
        path: generatedOperationPath("createFileDownloadUrl", {
          path: { id: fileId },
        }),
        retryMode: "none",
      }),
    );
  });

  it("rejects a signed grant with a non-HTTP scheme before opening it", () => {
    expect(() =>
      adaptEmployeeDocumentDownloadGrant({
        downloadUrl: "javascript:alert(document.domain)",
        expiresAt: "2999-08-23T10:00:00Z",
      }),
    ).toThrow("Invalid signed download scheme");
    const openDownload = vi.fn();
    expect(openDownload).not.toHaveBeenCalled();
  });

  it("uses the exact employee lifecycle operation", async () => {
    request.mockResolvedValue({ data: [] } as never);

    await expect(loadEmployeeLifecycle("en", employeeId)).resolves.toEqual([]);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.lifecycle",
        path: generatedOperationPath("getEmployeeLifecycle", {
          path: { employeeId },
        }),
        retryMode: "safe-read",
      }),
    );
  });
});
