import { describe, expect, it, vi } from "vitest";
import type { CurrentScope } from "@shared/scope/current-scope";
import { branchSelectorReadPlan } from "./access-plan";
import { adaptOutletList, branchSelectionRemainsAuthorized } from "./model";
import { writeRecentBranchScope } from "./recent-scopes";
import { selectBranchScope } from "./scope-selection";
import { Permission } from "@shared/permissions/permission-catalogue";

const outletDto = {
  id: "outlet-1",
  ikalCompanyId: "company-1",
  legalEntityId: "legal-1",
  legalEntityNameEn: "Ikal Foods LLC",
  legalEntityNameAr: "شركة إكال للأغذية",
  brandId: "brand-1",
  brandNameEn: "Brand",
  brandNameAr: "علامة",
  nameEn: "Outlet",
  nameAr: "فرع",
  outletType: "PHYSICAL",
  city: "Riyadh",
  status: "ACTIVE",
  weeklyHours: [],
};
const scope: CurrentScope = {
  company: { id: "company-1", label: "Company" },
  legalEntity: { id: "old-legal", label: "Old" },
  brand: { id: "old-brand", label: "Old brand" },
  outlet: null,
  kitchen: null,
};

describe("Branch Selector authorization and scope", () => {
  it("plans each read only from effective permission and contract availability", () => {
    expect(branchSelectorReadPlan(new Set([Permission.OutletRead]))).toEqual({
      loadOutlets: true,
      loadKitchens: false,
      loadBrandKitchenAssignments: false,
    });
    expect(
      branchSelectorReadPlan(
        new Set([Permission.OutletRead, Permission.KitchenRead]),
        true,
      ),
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

  it("atomically replaces stale parents with the selected branch hierarchy", async () => {
    const outlet = adaptOutletList([outletDto])[0];
    if (outlet === undefined) {
      throw new Error("Expected branch options");
    }
    const changeScope = vi.fn().mockResolvedValue(undefined);
    await selectBranchScope({
      outlet,
      currentScope: scope,
      changeScope,
    });
    expect(changeScope).toHaveBeenCalledWith({
      company: scope.company,
      legalEntity: {
        id: "legal-1",
        label: "Ikal Foods LLC",
        labels: { en: "Ikal Foods LLC", ar: "شركة إكال للأغذية" },
      },
      brand: {
        id: "brand-1",
        label: "Brand",
        labels: { en: "Brand", ar: "علامة" },
      },
      outlet: {
        id: "outlet-1",
        label: "Outlet",
        labels: { en: "Outlet", ar: "فرع" },
      },
      kitchen: null,
      department: null,
      salesChannel: null,
      self: null,
    });
  });

  it("rejects inactive and guessed cross-outlet scope selections", () => {
    const outlets = adaptOutletList([
      outletDto,
      { ...outletDto, id: "outlet-2", status: "INACTIVE" },
    ]);
    expect(branchSelectionRemainsAuthorized(outlets, "outlet-2")).toBe(false);
    expect(branchSelectionRemainsAuthorized(outlets, "outlet-1")).toBe(true);
    expect(branchSelectionRemainsAuthorized(outlets, "guessed-outlet")).toBe(
      false,
    );
  });
});
