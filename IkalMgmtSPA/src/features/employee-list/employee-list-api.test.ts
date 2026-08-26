import { beforeEach, describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import { loadEmployees } from "./api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);
const id = "00000000-0000-4000-8000-000000000001";

describe("Employee List generated API", () => {
  beforeEach(() => request.mockReset());

  it("sends search, scope filters, document expiry, and bounded pagination to the canonical operation", async () => {
    request.mockResolvedValue({
      data: {
        content: [],
        page: 2,
        size: 50,
        totalElements: 0,
        totalPages: 0,
        hasNext: false,
        hasPrevious: false,
      },
    } as never);

    await loadEmployees("en", {
      legalEntityId: id,
      departmentId: id,
      brandId: id,
      outletId: id,
      status: "ACTIVE",
      documentExpiry: "EXPIRED",
      query: " موظف اختبار ",
      page: 2,
      size: 50,
    });

    const query = new URLSearchParams(
      "page=2&size=50" +
        `&legalEntityId=${id}&departmentId=${id}&brandId=${id}&outletId=${id}` +
        "&status=ACTIVE&documentExpiry=EXPIRED&q=%D9%85%D9%88%D8%B8%D9%81+%D8%A7%D8%AE%D8%AA%D8%A8%D8%A7%D8%B1",
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "hr.employees.list",
        path: generatedOperationPath("searchEmployees", { query }),
        retryMode: "safe-read",
      }),
    );
  });

  it("rejects an oversized page before making a request", async () => {
    await expect(
      loadEmployees("en", {
        legalEntityId: null,
        departmentId: null,
        brandId: null,
        outletId: null,
        status: null,
        documentExpiry: null,
        query: null,
        page: 0,
        size: 101,
      }),
    ).rejects.toThrow("Invalid size");
    expect(request).not.toHaveBeenCalled();
  });
});
