import { describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { OrderDetailClient } from "./api";
import {
  invalidateAfterOrderTransition,
  requireOrderActionConfirmation,
} from "./mutation-safety";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const orderId = "00000000-0000-4000-8000-000000000001";

describe("Order Detail API and mutation safety", () => {
  it("loads the verified detail path as a safe read", async () => {
    const request = vi.fn().mockResolvedValue({ success: true });
    const client = new OrderDetailClient({ request } as never, () => "en");
    await client.load(orderId);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "orders.detail.read",
        path: generatedOperationPath("getOrder", { path: { id: orderId } }),
        retryMode: "safe-read",
      }),
    );
  });

  it.each([
    ["ACCEPT", "accept"],
    ["SEND_TO_KITCHEN", "sendToKitchen"],
    ["MARK_PREPARING", "markPreparing"],
    ["MARK_READY", "markReady"],
    ["OUT_FOR_DELIVERY", "markOutForDelivery"],
    ["COMPLETE", "complete_1"],
    ["CANCEL", "cancel"],
  ] as const)(
    "maps %s to the implemented POST endpoint",
    async (action, operationId) => {
      const request = vi.fn().mockResolvedValue({ success: true });
      const client = new OrderDetailClient({ request } as never, () => "ar");
      await client.transition(orderId, action);
      expect(request).toHaveBeenCalledWith(
        expect.objectContaining({
          path: generatedOperationPath(operationId, { path: { id: orderId } }),
          method: "POST",
          retryMode: "none",
        }),
      );
    },
  );

  it("sends a cancellation reason and never retries the mutation automatically", async () => {
    const request = vi.fn().mockResolvedValue({ success: true });
    const client = new OrderDetailClient({ request } as never, () => "en");
    await client.transition(orderId, "CANCEL", "Customer request");
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        method: "POST",
        retryMode: "none",
        body: JSON.stringify({ reason: "Customer request" }),
      }),
    );
  });

  it("requires a cancellation reason before confirmation", () => {
    const confirm = vi.fn(() => true);
    expect(
      requireOrderActionConfirmation(
        { orderId, action: "CANCEL", reason: " " },
        confirm,
      ),
    ).toBe(false);
    expect(confirm).not.toHaveBeenCalled();
    expect(
      requireOrderActionConfirmation(
        { orderId, action: "CANCEL", reason: "Customer request" },
        confirm,
      ),
    ).toBe(true);
  });

  it("invalidates detail, board and dashboard after transitions", async () => {
    const invalidateQueries = vi.fn(() => Promise.resolve());
    await invalidateAfterOrderTransition(
      { invalidateQueries } as never,
      scope,
      orderId,
    );
    expect(invalidateQueries).toHaveBeenCalledTimes(3);
    expect(invalidateQueries).toHaveBeenCalledWith({
      queryKey: [
        "orders",
        "detail",
        "company",
        "legal",
        "brand",
        "outlet",
        "kitchen",
        orderId,
      ],
      refetchType: "active",
    });
  });
});
