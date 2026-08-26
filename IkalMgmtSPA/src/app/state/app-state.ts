import { create } from "zustand";

import { requestLifecycle } from "@shared/api/client/request-lifecycle";
import { cancelActiveApiRequests } from "@shared/api/client/request";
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
import { enforceBackendBackedFeatureFlags } from "@shared/config/feature-flags";
import {
  clearScopePreference,
  emptySelectedScopeIds,
  placeholderScope,
  readScopePreference,
  selectedScopeIds,
  type SelectedScopeIds,
  writeScopePreference,
} from "./scope-preference";

export type { SelectedScopeIds } from "./scope-preference";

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
  readonly changeCurrentScope: (
    scope: CurrentScope,
    destination?: string,
  ) => Promise<void>;
  readonly initializeCurrentScope: (scope: CurrentScope) => void;
  readonly replaceFeatureFlags: (
    flags: Readonly<Record<string, boolean>>,
  ) => void;
  readonly resetForLogout: () => Promise<void>;
}

const initialScopeIds = readScopePreference();
const initialCurrentScope: CurrentScope = placeholderScope(initialScopeIds);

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
    cancelActiveApiRequests("scope-change");
    await clearServerState();
    const frozen = Object.freeze({ ...selectedScopeIds });
    writeScopePreference(frozen);
    set({ selectedScopeIds: frozen, currentScope: placeholderScope(frozen) });
  },
  changeCurrentScope: async (currentScope, destination = "/dashboard") => {
    await prepareScopeTransition(destination);
    const frozen = Object.freeze({ ...currentScope });
    const ids = selectedScopeIds(frozen);
    writeScopePreference(ids);
    set({ currentScope: frozen, selectedScopeIds: ids });
  },
  initializeCurrentScope: (currentScope) => {
    const frozen = Object.freeze({ ...currentScope });
    const ids = selectedScopeIds(frozen);
    writeScopePreference(ids);
    set({ currentScope: frozen, selectedScopeIds: ids });
  },
  replaceFeatureFlags: (featureFlags) => {
    set({ featureFlags: enforceBackendBackedFeatureFlags(featureFlags) });
  },
  resetForLogout: async () => {
    await clearSensitiveRuntimeData();
    clearScopePreference();
    set({
      locale: readLocalePreference(),
      navigationExpanded: true,
      selectedScopeIds: emptySelectedScopeIds,
      currentScope: placeholderScope(emptySelectedScopeIds),
      featureFlags: Object.freeze({}),
    });
  },
}));
