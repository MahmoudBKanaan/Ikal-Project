import { beforeEach, describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import { loadDeliveryBoard } from "./api";

vi.mock("@shared/api/client/request", () => ({
  apiRequest: vi.fn(),
  dangerousApiMutation: vi.fn(),
}));

const request = vi.mocked(apiRequest);
const meta = {
  requestId: "request",
  timestamp: "2026-08-25T10:00:00Z",
  locale: "en" as const,
  direction: "LTR" as const,
};

describe("Delivery board startup API", () => {
  beforeEach(() => request.mockReset());

  it("loads deliveries, zones, and couriers through generated safe-read operations", async () => {
    request.mockResolvedValue({
      success: true,
      data: [],
      error: null,
      meta,
    });

    await expect(loadDeliveryBoard("en", "outlet")).resolves.toEqual({
      deliveries: [],
      zones: [],
      couriers: [],
    });
    expect(request).toHaveBeenCalledTimes(3);
    for (const operationId of [
      "searchDeliveries",
      "searchDeliveryZones",
      "searchDeliveryCouriers",
    ] as const) {
      expect(request).toHaveBeenCalledWith(
        expect.objectContaining({
          path: generatedOperationPath(operationId, {
            query: { outletId: "outlet" },
          }),
          retryMode: "safe-read",
        }),
      );
    }
  });
});
