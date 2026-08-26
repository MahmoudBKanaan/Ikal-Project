import { beforeEach, describe, expect, it, vi } from "vitest";
import { apiRequest } from "@shared/api/client/request";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  loadAllowedOrderActions,
  loadOrdersBoard,
  transitionOrder,
} from "./api";
import { defaultOrdersBoardFilters, ordersBoardSearchParams } from "./model";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);
const meta = {
  requestId: "request",
  timestamp: "2026-08-23T10:00:00Z",
  locale: "en" as const,
  direction: "LTR" as const,
};
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Orders Board generated API contracts", () => {
  beforeEach(() => request.mockReset());

  it("uses the generated order search operation rather than a colliding search id", async () => {
    request.mockResolvedValue({
      success: true,
      data: { orders: [], page: 0, size: 20, totalElements: 0, totalPages: 0 },
      error: null,
      meta,
    });
    await loadOrdersBoard("en", scope, defaultOrdersBoardFilters);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("searchOrders", {
          query: ordersBoardSearchParams(scope, defaultOrdersBoardFilters),
        }),
        retryMode: "safe-read",
      }),
    );
  });

  it("parses a versioned allowed-action response", async () => {
    request.mockResolvedValue({
      success: true,
      data: { version: 9, validActions: ["MARK_READY"] },
      error: null,
      meta,
    });
    await expect(loadAllowedOrderActions("en", "order/id")).resolves.toEqual({
      version: 9,
      validActions: ["MARK_READY"],
    });
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("getAllowedActions", {
          path: { id: "order/id" },
        }),
        retryMode: "safe-read",
      }),
    );
  });

  it("uses generated transition operations without automatic retry", async () => {
    request.mockResolvedValue({ success: true, data: {}, error: null, meta });
    await transitionOrder("en", "order/id", "OUT_FOR_DELIVERY");
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        method: "POST",
        path: generatedOperationPath("markOutForDelivery", {
          path: { id: "order/id" },
        }),
        retryMode: "none",
      }),
    );
  });

  it("sends the required cancellation reason as JSON without retry", async () => {
    request.mockResolvedValue({ success: true, data: {}, error: null, meta });
    await transitionOrder(
      "en",
      "order/id",
      "CANCEL",
      "Customer requested cancellation",
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        body: JSON.stringify({ reason: "Customer requested cancellation" }),
        headers: { "Content-Type": "application/json" },
        method: "POST",
        path: generatedOperationPath("cancel", {
          path: { id: "order/id" },
        }),
        retryMode: "none",
      }),
    );
  });

  it("rejects cancellation without a reason before calling the backend", async () => {
    await expect(
      transitionOrder("en", "order/id", "CANCEL", " "),
    ).rejects.toThrow("Cancellation reason is required");
    expect(request).not.toHaveBeenCalled();
  });
});
