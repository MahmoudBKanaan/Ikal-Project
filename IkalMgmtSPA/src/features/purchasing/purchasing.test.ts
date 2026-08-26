import { describe, expect, it } from "vitest";
import {
  adaptOrders,
  allowedOrderActions,
  outstandingQuantity,
  purchasingPolicy,
  purchasingQueryKey,
  type PurchaseOrderView,
} from "./model";

const scope = {
  company: { id: "company", label: "Ikal" },
  legalEntity: { id: "entity", label: "Entity" },
  brand: null,
  outlet: null,
  kitchen: null,
} as const;
const raw = {
  id: "order",
  legalEntityId: "entity",
  supplierId: "supplier",
  orderNumber: "PO-41",
  status: "PARTIALLY_RECEIVED",
  currency: "SAR",
  subtotal: "999999999999.99",
  taxTotal: "0.01",
  grandTotal: "1000000000000.00",
  orderDate: "2026-08-23",
  expectedDate: null,
  notes: null,
  submittedAt: "2026-08-23T08:00:00Z",
  approvedAt: "2026-08-23T09:00:00Z",
  cancellationReason: null,
  lines: [
    {
      id: "line",
      lineNumber: 1,
      inventoryItemId: "item",
      quantity: "9007199254740993.0000",
      receivedQuantity: "0.0001",
      unitPrice: "1.0000",
      taxRate: "15.0000",
      subtotal: "9007199254740993.00",
      taxAmount: "1351079888211148.95",
      total: "10358279142952141.95",
    },
  ],
};

describe("IFM-41 purchasing contracts", () => {
  it("keeps server totals as exact strings and never coerces them to numbers", () => {
    const order = adaptOrders([raw]).at(0);
    expect(order).toBeDefined();
    if (order === undefined) throw new Error("fixture was not adapted");
    expect(order.grandTotal).toBe("1000000000000.00");
    const line = order.lines.at(0);
    expect(line).toBeDefined();
    if (line === undefined) throw new Error("fixture line was not adapted");
    expect(outstandingQuantity(line)).toBe("9007199254740992.9999");
    expect(() => adaptOrders([{ ...raw, grandTotal: 1000000000000 }])).toThrow(
      "must be text",
    );
    expect(purchasingPolicy.serverOwnsTotals).toBe(true);
  });
  it("derives controls only from canonical order state", () => {
    const order = adaptOrders([raw]).at(0);
    expect(order).toBeDefined();
    if (order === undefined) throw new Error("fixture was not adapted");
    expect(allowedOrderActions(order)).toEqual({
      edit: false,
      submit: false,
      approve: false,
      cancel: false,
      receive: true,
    });
    const submitted: PurchaseOrderView = { ...order, status: "SUBMITTED" };
    expect(allowedOrderActions(submitted)).toEqual({
      edit: false,
      submit: false,
      approve: true,
      cancel: true,
      receive: false,
    });
  });
  it("isolates reads by exact scope and locale", () => {
    expect(purchasingQueryKey(scope, "ar")).toEqual([
      "purchasing",
      "workspace",
      {
        companyId: "company",
        legalEntityId: "entity",
        brandId: null,
        outletId: null,
        kitchenId: null,
        departmentId: null,
        salesChannelId: null,
        selfId: null,
      },
      "ar",
      null,
      {},
    ]);
    expect(purchasingPolicy.mutationRetries).toBe(false);
    expect(purchasingPolicy.receiptsPostImmutableStock).toBe(true);
  });
});
