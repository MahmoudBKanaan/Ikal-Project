import type { CurrentScope } from "@shared/scope/current-scope";

/** No approved operations, DTOs, or permission codes exist yet. */
export const storageLocationPermissionContract = null;

export interface StorageLocationsViewModel {
  readonly locations: readonly never[];
  readonly contractStatus: "inactive";
}

export function inactiveStorageLocations(): StorageLocationsViewModel {
  return Object.freeze({
    locations: Object.freeze([]),
    contractStatus: "inactive",
  });
}

export function storageLocationsQueryKey(scope: CurrentScope) {
  return [
    "inventory",
    "storage-locations",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export function mayAccessStorageLocations(
  effectivePermissions: ReadonlySet<string>,
): false {
  void effectivePermissions;
  return false;
}

export const storageLocationsPrivacyPolicy = Object.freeze({
  persist: false,
  urlPayloads: false,
  logPayloads: false,
  analyticsPayloads: false,
  screenshotsContainBusinessData: false,
  fixturesContainBusinessData: false,
  clearOnScopeChange: true,
});

export const storageLocationsDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  timeSource: "backend-instants-only",
  moneySource: "backend-exact-values-only",
  clientCalculations: false,
});

export const storageLocationsCapabilityBoundary = Object.freeze({
  allowedAfterActivation: Object.freeze(["location-administration"]),
  separatelyGated: Object.freeze([
    "stock-balances",
    "quantities",
    "movements",
    "transfers",
    "receiving",
    "issuing",
    "stock-counts",
    "reservations",
    "procurement",
    "suppliers",
    "costing",
    "valuation",
    "replenishment",
    "inventory-reporting",
  ]),
});

export type StorageLocationsState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "filtered-empty"
        | "disabled"
        | "permission-limited"
        | "not-found"
        | "validation"
        | "conflict"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "submitting"
        | "contract-unavailable";
    }
  | { readonly kind: "success"; readonly data: StorageLocationsViewModel };
