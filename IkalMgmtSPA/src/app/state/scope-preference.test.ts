import type { CurrentScope } from "@shared/scope/current-scope";
import {
  clearScopePreference,
  emptySelectedScopeIds,
  placeholderScope,
  readScopePreference,
  scopePreferenceStorageKey,
  selectedScopeIds,
  writeScopePreference,
} from "./scope-preference";

describe("session scope preference", () => {
  beforeEach(() => {
    sessionStorage.clear();
  });

  it("persists identifiers only and restores them after a page reload", () => {
    const scope: CurrentScope = {
      company: { id: "company", label: "Ikal" },
      legalEntity: { id: "legal", label: "Ikal Foods LLC" },
      brand: { id: "brand", label: "Luqma" },
      outlet: { id: "outlet", label: "Luqma Branch" },
      kitchen: { id: "kitchen", label: "Main Kitchen" },
      department: null,
      salesChannel: null,
      self: null,
    };
    writeScopePreference(selectedScopeIds(scope));

    expect(sessionStorage.getItem(scopePreferenceStorageKey())).toBe(
      JSON.stringify({
        companyId: "company",
        legalEntityId: "legal",
        brandId: "brand",
        outletId: "outlet",
        kitchenId: "kitchen",
        departmentId: null,
        salesChannelId: null,
        selfId: null,
      }),
    );
    expect(placeholderScope(readScopePreference())).toMatchObject({
      company: { id: "company" },
      legalEntity: { id: "legal" },
      brand: { id: "brand" },
      outlet: { id: "outlet" },
      kitchen: { id: "kitchen" },
    });
  });

  it("rejects malformed stored data and clears it on logout", () => {
    sessionStorage.setItem(scopePreferenceStorageKey(), "not-json");
    expect(readScopePreference()).toBe(emptySelectedScopeIds);
    clearScopePreference();
    expect(sessionStorage.getItem(scopePreferenceStorageKey())).toBeNull();
  });
});
