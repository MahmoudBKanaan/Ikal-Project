import { describe, expect, it } from "vitest";

import { adaptDashboard } from "./api";

describe("dashboard transport adapter", () => {
  it("adapts the single authoritative aggregate and preserves omitted sections", () => {
    const result = adaptDashboard({
      generatedAt: "2030-01-01T00:00:00Z",
      orderStages: { PREPARING: 2, READY: 1 },
      unresolvedComplaints: 4,
      inventoryItems: 8,
      finance: { purchaseOrders: 3, unpostedJournals: 2 },
      quickActions: [
        {
          code: "orders",
          route: "/orders",
          requiredPermission: "orders.order.read",
        },
      ],
    });

    expect(result.orderKpis?.orderCount).toBe(3);
    expect(result.unresolvedComplaints).toBe(4);
    expect(result.openApplications).toBeNull();
    expect(result.inventoryItems).toBe(8);
    expect(result.finance).toEqual({
      purchaseOrders: 3,
      payrollRuns: null,
      unpostedJournals: 2,
    });
    expect(result.quickActions[0]?.href).toBe("/orders");
  });

  it("fails closed for malformed counts", () => {
    expect(() =>
      adaptDashboard({
        generatedAt: "2030-01-01T00:00:00Z",
        orderStages: null,
        inventoryItems: "8",
        quickActions: [],
      }),
    ).toThrow(/dashboard count/u);
  });
});
