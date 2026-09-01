import { describe, expect, it } from "vitest";
import { parseCashierOrderResponse } from "./api";

describe("Cashier order API", () => {
  it("parses the durable thermal bill print state", () => {
    expect(
      parseCashierOrderResponse({
        id: "order-id",
        orderNumber: "IK-1001",
        status: "PLACED",
        subtotal: "20.0000",
        discountTotal: "0.0000",
        taxTotal: "3.0000",
        grandTotal: "23.0000",
        currency: "SAR",
        payment: {
          id: "payment-id",
          method: "MADA",
          status: "INITIATED",
          amount: "23.0000",
          currency: "SAR",
        },
        billPrint: {
          jobId: "bill-job-id",
          status: "QUEUED",
          printerName: "Front counter",
        },
      }),
    ).toMatchObject({
      id: "order-id",
      billPrint: {
        jobId: "bill-job-id",
        status: "QUEUED",
        printerName: "Front counter",
      },
    });
  });

  it("does not report a created order as failed during a rolling backend update", () => {
    expect(
      parseCashierOrderResponse({
        id: "legacy-order-id",
        orderNumber: "IK-1002",
        status: "PLACED",
        subtotal: "20.0000",
        discountTotal: "0.0000",
        taxTotal: "3.0000",
        grandTotal: "23.0000",
        currency: "SAR",
        payment: null,
      }),
    ).toMatchObject({ id: "legacy-order-id", billPrint: null });
  });
});
