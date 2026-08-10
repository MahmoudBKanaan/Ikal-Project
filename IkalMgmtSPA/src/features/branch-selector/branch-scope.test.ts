import { describe, expect, it, vi } from "vitest";
import type { CurrentScope } from "@shared/scope/current-scope";
import { branchSelectorReadPlan } from "./access-plan";
import { adaptKitchenList, adaptOutletList } from "./model";
import { writeRecentBranchScope } from "./recent-scopes";
import { selectBranchScope } from "./scope-selection";

const outletDto = {
  id: "outlet-1",
  ikalCompanyId: "company-1",
  legalEntityId: null,
  brandId: "brand-1",
  nameEn: "Outlet",
  nameAr: "فرع",
  outletType: "PHYSICAL",
  city: "Riyadh",
  status: "ACTIVE",
};
const kitchenDto = {
  id: "kitchen-1",
  ikalCompanyId: "company-1",
  outletId: "outlet-1",
  nameEn: "Kitchen",
  nameAr: "مطبخ",
  kitchenType: "CENTRAL",
  status: "ACTIVE",
};
const scope: CurrentScope = {
  company: { id: "company-1", label: "Company" },
  legalEntity: { id: "old-legal", label: "Old" },
  brand: { id: "brand-1", label: "Brand" },
  outlet: null,
  kitchen: null,
};

describe("Branch Selector authorization and scope", () => {
  it("plans each read only from effective permission and contract availability", () => {
    expect(branchSelectorReadPlan(new Set(["outlet.read"]))).toEqual({
      loadOutlets: true,
      loadKitchens: false,
      loadBrandKitchenAssignments: false,
    });
    expect(
      branchSelectorReadPlan(new Set(["outlet.read", "kitchen.read"]), true),
    ).toEqual({
      loadOutlets: true,
      loadKitchens: true,
      loadBrandKitchenAssignments: true,
    });
  });

  it("stores at most five recent opaque outlet/kitchen pairs", () => {
    const storage = { setItem: vi.fn() };
    const recent = Array.from({ length: 5 }, (_, index) => ({
      outletId: `00000000-0000-4000-8000-00000000000${String(index)}`,
      kitchenId: null,
    }));
    const result = writeRecentBranchScope(
      {
        outletId: "00000000-0000-4000-8000-000000000010",
        kitchenId: "00000000-0000-4000-8000-000000000011",
      },
      recent,
      storage,
    );
    expect(result).toHaveLength(5);
    expect(JSON.stringify(result)).not.toContain("Riyadh");
    expect(storage.setItem).toHaveBeenCalledOnce();
  });

  it("changes scope through the cache-clearing transition boundary", async () => {
    const outlet = adaptOutletList([outletDto])[0];
    const kitchen = adaptKitchenList([kitchenDto])[0];
    if (outlet === undefined || kitchen === undefined) {
      throw new Error("Expected branch options");
    }
    const changeScope = vi.fn().mockResolvedValue(undefined);
    await selectBranchScope({
      outlet,
      kitchen,
      currentScope: scope,
      changeScope,
    });
    expect(changeScope).toHaveBeenCalledWith({
      company: scope.company,
      legalEntity: null,
      brand: scope.brand,
      outlet: { id: "outlet-1", label: "Outlet" },
      kitchen: { id: "kitchen-1", label: "Kitchen" },
      department: null,
      salesChannel: null,
    });
  });
});
