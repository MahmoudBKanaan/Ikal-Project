import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiRequest } from "@shared/api/client/request";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptEmployeeDocumentDownloadGrant,
  downloadEmployeeDocument,
  loadEmployeeHrRequests,
  loadEmployeeLifecycle,
} from "./api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);
const employeeId = "00000000-0000-4000-8000-000000000001";
const fileId = "00000000-0000-4000-8000-000000000002";

describe("Employee Detail generated API", () => {
  beforeEach(() => request.mockReset());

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

  it("restricts the HR request search to the employee", async () => {
    request.mockResolvedValue({ data: [] } as never);

    await loadEmployeeHrRequests("en", employeeId);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.hr-requests",
        path: generatedOperationPath("searchHRRequests", {
          query: new URLSearchParams({ employeeId }),
        }),
        retryMode: "safe-read",
      }),
    );
  });
});
