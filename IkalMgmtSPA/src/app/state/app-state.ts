import { create } from "zustand";

import { requestLifecycle } from "@shared/api/client/request-lifecycle";
import {
  clearServerState,
  refreshLocalizedServerState,
} from "@shared/api/server-state";
import { clearSensitiveRuntimeData } from "@shared/auth/session-cleanup";
import type { CurrentScope } from "@shared/scope/current-scope";
import { prepareScopeTransition } from "@shared/scope/scope-transition";
import {
  readLocalePreference,
  writeLocalePreference,
} from "@shared/localization/locale-preference";

export interface SelectedScopeIds {
  readonly companyId: string | null;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly outletId: string | null;
  readonly kitchenId: string | null;
}

interface AppState {
  readonly locale: "ar" | "en";
  readonly navigationExpanded: boolean;
  readonly selectedScopeIds: SelectedScopeIds;
  readonly currentScope: CurrentScope;
  readonly featureFlags: Readonly<Record<string, boolean>>;
  readonly setLocale: (locale: "ar" | "en") => void;
  readonly setNavigationExpanded: (expanded: boolean) => void;
  readonly changeSelectedScopeIds: (
    scopeIds: SelectedScopeIds,
  ) => Promise<void>;
  readonly changeCurrentScope: (scope: CurrentScope) => Promise<void>;
  readonly replaceFeatureFlags: (
    flags: Readonly<Record<string, boolean>>,
  ) => void;
  readonly resetForLogout: () => Promise<void>;
}

const initialScopeIds: SelectedScopeIds = Object.freeze({
  companyId: null,
  legalEntityId: null,
  brandId: null,
  outletId: null,
  kitchenId: null,
});
const initialCurrentScope: CurrentScope = Object.freeze({
  company: null,
  legalEntity: null,
  brand: null,
  outlet: null,
  kitchen: null,
});

export const useAppState = create<AppState>((set) => ({
  locale: readLocalePreference(),
  navigationExpanded: true,
  selectedScopeIds: initialScopeIds,
  currentScope: initialCurrentScope,
  featureFlags: Object.freeze({}),
  setLocale: (locale) => {
    requestLifecycle.cancelAll("locale-change");
    writeLocalePreference(locale);
    set({ locale });
    void refreshLocalizedServerState();
  },
  setNavigationExpanded: (navigationExpanded) => {
    set({ navigationExpanded });
  },
  changeSelectedScopeIds: async (selectedScopeIds) => {
    requestLifecycle.cancelAll("scope-change");
    await clearServerState();
    set({ selectedScopeIds: Object.freeze({ ...selectedScopeIds }) });
  },
  changeCurrentScope: async (currentScope) => {
    await prepareScopeTransition("/");
    set({ currentScope: Object.freeze({ ...currentScope }) });
  },
  replaceFeatureFlags: (featureFlags) => {
    set({ featureFlags: Object.freeze({ ...featureFlags }) });
  },
  resetForLogout: async () => {
    await clearSensitiveRuntimeData();
    set({
      locale: readLocalePreference(),
      navigationExpanded: true,
      selectedScopeIds: initialScopeIds,
      currentScope: initialCurrentScope,
      featureFlags: Object.freeze({}),
    });
  },
}));
