import { useAppState } from "./app-state";
import { queryClient } from "@shared/api/server-state";
import { scopePreferenceStorageKey } from "./scope-preference";

describe("safe app state", () => {
  afterEach(async () => {
    await useAppState.getState().resetForLogout();
  });

  it("stores only selected scope identifiers and safe preferences", async () => {
    queryClient.setQueryData(["customer", "sensitive"], { name: "private" });
    useAppState.getState().setLocale("en");
    useAppState.getState().setNavigationExpanded(false);
    useAppState.getState().replaceFeatureFlags({
      dashboardAggregate: true,
      customerList: true,
    });
    await useAppState.getState().changeSelectedScopeIds({
      companyId: "company-1",
      legalEntityId: null,
      brandId: null,
      outletId: null,
      kitchenId: null,
    });

    expect(useAppState.getState()).toMatchObject({
      locale: "en",
      navigationExpanded: false,
      selectedScopeIds: { companyId: "company-1" },
      featureFlags: {
        dashboardAggregate: true,
        customerList: true,
      },
    });
    expect(queryClient.getQueryData(["customer", "sensitive"])).toBeUndefined();
    expect("persist" in useAppState).toBe(false);
    expect(localStorage.getItem("ikal-ifm.preference.locale")).toBe("en");
    expect(sessionStorage.getItem(scopePreferenceStorageKey())).toContain(
      '"companyId":"company-1"',
    );
  });

  it("invalidates localized cache data without clearing scope or session state", async () => {
    queryClient.setQueryData(["localized", "dashboard"], { title: "قديم" });
    useAppState.getState().replaceFeatureFlags({ menuList: true });
    useAppState.getState().setLocale("en");

    await vi.waitFor(() => {
      expect(
        queryClient.getQueryState(["localized", "dashboard"])?.isInvalidated,
      ).toBe(true);
    });
    expect(useAppState.getState().featureFlags).toMatchObject({
      menuList: true,
    });
    expect(queryClient.getQueryData(["localized", "dashboard"])).toEqual({
      title: "قديم",
    });
  });
});
