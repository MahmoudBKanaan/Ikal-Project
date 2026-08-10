import type { CurrentScope } from "@shared/scope/current-scope";

/**
 * No permission codes or operational DTOs are defined until the quarantined backend
 * delivery module is formally activated and frozen in OpenAPI.
 */
export const deliveryPermissionContract = null;

export const deliveryBoardPrivacyPolicy = Object.freeze({
  persist: false,
  urlFields: Object.freeze([
    "customer",
    "courier",
    "phone",
    "address",
    "coordinates",
    "route",
  ]),
  logPayloads: false,
  analyticsPayloads: false,
  fixturesContainPii: false,
});

export const deliveryBoardDisplayPolicy = Object.freeze({
  timeZone: "Asia/Riyadh",
  moneySource: "backend-exact-values",
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  liveTracking: "prohibited-until-approved",
});

export interface DeliveryBoardViewModel {
  readonly deliveries: readonly never[];
  readonly contractStatus: "inactive";
}

export function inactiveDeliveryBoard(): DeliveryBoardViewModel {
  return Object.freeze({
    deliveries: Object.freeze([]),
    contractStatus: "inactive",
  });
}

export function deliveryBoardQueryKey(scope: CurrentScope) {
  return [
    "delivery",
    "board",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export function mayAccessDeliveryBoard(
  effectivePermissions: ReadonlySet<string>,
): false {
  void effectivePermissions;
  return false;
}

export type DeliveryBoardState =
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
  | { readonly kind: "success"; readonly board: DeliveryBoardViewModel };
