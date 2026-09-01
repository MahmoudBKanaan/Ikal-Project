import { beforeEach, describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest, dangerousApiMutation } from "@shared/api/client/request";
import { loadDeliveryBoard, runDeliveryAction } from "./api";

vi.mock("@shared/api/client/request", () => ({
  apiRequest: vi.fn(),
  dangerousApiMutation: vi.fn(),
}));

const request = vi.mocked(apiRequest);
const mutation = vi.mocked(dangerousApiMutation);
const meta = {
  requestId: "request",
  timestamp: "2026-08-25T10:00:00Z",
  locale: "en" as const,
  direction: "LTR" as const,
};

describe("Delivery board startup API", () => {
  beforeEach(() => {
    request.mockReset();
    mutation.mockReset();
  });

  it("loads deliveries, zones, and carriers through generated safe-read operations", async () => {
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
      "searchDeliveryCarriers",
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

  it("accepts the paginated collection shape returned by the live backend", async () => {
    request.mockResolvedValue({
      success: true,
      data: [],
      error: null,
      meta,
    });

    await loadDeliveryBoard("en", "outlet");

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
    }
  });

  it("posts the delivered transition through its generated idempotent endpoint", async () => {
    mutation.mockResolvedValue({
      success: true,
      data: {},
      error: null,
      meta,
    } as never);

    await runDeliveryAction("en", "delivery-1", "DELIVERED");

    expect(mutation).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "delivery.markDeliveryDelivered",
        path: generatedOperationPath("markDeliveryDelivered", {
          path: { id: "delivery-1" },
        }),
        method: "POST",
      }),
    );
    const mutationRequest = mutation.mock.calls.at(0)?.[0];
    expect(mutationRequest?.replayProtection.kind).toBe("idempotency-key");
    expect(mutationRequest?.replayProtection.value).toEqual(expect.any(String));
  });
});
