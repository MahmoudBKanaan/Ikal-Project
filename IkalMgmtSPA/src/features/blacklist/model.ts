import type { CurrentScope } from "@shared/scope/current-scope";

export const blacklistContractStatus = Object.freeze({
  auditedDomainServiceExists: true,
  httpApiExists: false,
  responseDtoExists: false,
  openApiExists: false,
  mvpScopeApproved: false,
  routePermissionApproved: false,
});

export const blacklistPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  customerOrCaseDataAllowedInUrl: false,
  payloadsAllowedInLogsOrAnalytics: false,
  clearOnLogoutOrScopeChange: true,
  successProjectionAvailable: false,
});

export const blacklistAuthorityPolicy = Object.freeze({
  browserCalculatesFraudScore: false,
  browserCalculatesRiskScore: false,
  browserInfersEffectiveCustomerStatus: false,
  irreversibleActionRequiresConfirmation: true,
  actionRequiresReason: true,
  actionRequiresAuditAcknowledgement: true,
});

export function maySubmitBlacklistAction(input: {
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

export type BlacklistState =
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

export function blacklistQueryKey(scope: CurrentScope) {
  return [
    "customers",
    "blacklist",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export function mayActivateBlacklist(input: {
  readonly featureFlag: boolean;
  readonly productDecisionApproved: boolean;
  readonly httpApiAvailable: boolean;
  readonly permissionsApproved: boolean;
  readonly openApiAvailable: boolean;
}): boolean {
  return (
    input.featureFlag &&
    input.productDecisionApproved &&
    input.httpApiAvailable &&
    input.permissionsApproved &&
    input.openApiAvailable
  );
}
