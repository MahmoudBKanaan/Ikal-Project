import { describe, expect, it } from "vitest";

import { adaptDashboard } from "./api";
import type { CurrentScope } from "@shared/scope/current-scope";

const selectedBrandScope: CurrentScope = {
  company: { id: "00000000-0000-4000-8000-000000000001", label: "Ikal" },
  legalEntity: null,
  brand: {
    id: "00000000-0000-4000-8000-000000000002",
    label: "Scoped brand",
  },
  outlet: null,
  kitchen: null,
};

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

  it("fails closed when the backend projection belongs to another scope", () => {
    expect(() =>
      adaptDashboard(
        {
          generatedAt: "2030-01-01T00:00:00Z",
          scope: {
            ikalCompanyId: selectedBrandScope.company?.id,
            brandId: "00000000-0000-4000-8000-000000000099",
          },
          orderStages: { READY: 99 },
          quickActions: [],
        },
        selectedBrandScope,
      ),
    ).toThrow(/does not match the requested scope/u);
  });

  it("accepts only a projection tagged with the exact requested scope", () => {
    const result = adaptDashboard(
      {
        generatedAt: "2030-01-01T00:00:00Z",
        scope: {
          ikalCompanyId: selectedBrandScope.company?.id,
          brandId: selectedBrandScope.brand?.id,
        },
        orderStages: { READY: 2 },
        quickActions: [],
      },
      selectedBrandScope,
    );

    expect(result.orderKpis?.orderCount).toBe(2);
  });
});
