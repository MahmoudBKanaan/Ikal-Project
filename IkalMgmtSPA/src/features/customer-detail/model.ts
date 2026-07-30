import type { CurrentScope } from "@shared/scope/current-scope";

export const customerDetailContract = Object.freeze({
  summarySearchAvailable: true,
  addressesAvailable: true,
  completeProfileAvailable: false,
  consentHistoryAvailable: false,
  orderHistoryAvailable: false,
  complaintHistoryAvailable: false,
  ratingHistoryAvailable: false,
  statusMutationAvailable: false,
});

export const customerDetailPermissions = Object.freeze({
  read: "customer.read",
  sensitiveRead: "crm.customer.sensitive.read",
  statusAction: null,
});

export const customerDetailPrivacyPolicy = Object.freeze({
  opaqueRouteIdRequired: true,
  routeIdMayBeDisplayed: false,
  persistentCacheAllowed: false,
  payloadsAllowedInLogsOrAnalytics: false,
  clearOnLogoutOrScopeChange: true,
  successProjectionAvailable: false,
});

export type CustomerDetailSection =
  | "contact"
  | "consents"
  | "addresses"
  | "orders"
  | "complaints"
  | "ratings-comments"
  | "account-status"
  | "risk-blacklist";

export const customerDetailSectionPermissions = Object.freeze({
  contact: customerDetailPermissions.sensitiveRead,
  consents: null,
  addresses: customerDetailPermissions.read,
  orders: null,
  complaints: null,
  "ratings-comments": null,
  "account-status": null,
  "risk-blacklist": null,
} satisfies Readonly<Record<CustomerDetailSection, string | null>>);

export function mayLoadCustomerDetailSection(input: {
  readonly section: CustomerDetailSection;
  readonly selectedSection: CustomerDetailSection;
  readonly effectivePermissions: ReadonlySet<string>;
}): boolean {
  const permission = customerDetailSectionPermissions[input.section];
  return (
    input.section === input.selectedSection &&
    permission !== null &&
    input.effectivePermissions.has(permission)
  );
}

export function maySubmitCustomerLifecycleAction(input: {
  readonly actionPermission: string | null;
  readonly effectivePermissions: ReadonlySet<string>;
  readonly confirmed: boolean;
  readonly reason: string;
  readonly auditAcknowledged: boolean;
}): boolean {
  return (
    input.actionPermission !== null &&
    input.effectivePermissions.has(input.actionPermission) &&
    input.confirmed &&
    input.reason.trim().length > 0 &&
    input.auditAcknowledged
  );
}

export function customerDetailResourceState(
  status: number,
): "not-found" | "error" {
  return status === 403 || status === 404 ? "not-found" : "error";
}

export function customerDetailAccess(
  effectivePermissions: ReadonlySet<string>,
) {
  return Object.freeze({
    mayLoadBase: effectivePermissions.has(customerDetailPermissions.read),
    mayLoadSensitive: effectivePermissions.has(
      customerDetailPermissions.sensitiveRead,
    ),
    mayChangeStatus: false,
  });
}

export function customerDetailQueryKey(
  scope: CurrentScope,
  customerId: string,
) {
  return [
    "customers",
    "detail",
    customerId,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export type CustomerDetailState =
  | "loading"
  | "empty"
  | "filtered-empty"
  | "permission-limited"
  | "validation"
  | "conflict"
  | "rate-limited"
  | "not-found"
  | "integration-error"
  | "offline"
  | "disabled"
  | "submitting";
