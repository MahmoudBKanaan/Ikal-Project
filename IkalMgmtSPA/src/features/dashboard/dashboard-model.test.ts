import { describe, expect, it } from "vitest";

import type { CurrentScope } from "@shared/scope/current-scope";
import { dashboardProjectionQueryKey } from "./dashboard-model";

describe("dashboard projection query key", () => {
  it("isolates reads by every canonical scope identifier", () => {
    const scope: CurrentScope = {
      company: { id: "company-1", label: "Company" },
      legalEntity: { id: "legal-1", label: "Legal entity" },
      brand: { id: "brand-1", label: "Brand" },
      outlet: { id: "outlet-1", label: "Outlet" },
      kitchen: { id: "kitchen-1", label: "Kitchen" },
    };

    expect(dashboardProjectionQueryKey(scope)).toEqual([
      "dashboard",
      "projection",
      "company-1",
      "legal-1",
      "brand-1",
      "outlet-1",
      "kitchen-1",
    ]);
  });
});
