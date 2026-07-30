import type { CurrentScope } from "@shared/scope/current-scope";

export const loyaltyContractStatus = Object.freeze({
  backendModule: "QUARANTINED_POST_MVP",
  permissionCodesDefined: false,
  managementOpenApiDefined: false,
  settingsProjectionDefined: false,
});

export type LoyaltySettingsState =
  | "loading"
  | "empty"
  | "filtered-empty"
  | "permission-limited"
  | "validation"
  | "conflict"
  | "rate-limited"
  | "integration-error"
  | "offline"
  | "disabled"
  | "submitting";

export const loyaltyAuthorityPolicy = Object.freeze({
  browserCalculatesPoints: false,
  browserCalculatesEligibility: false,
  browserDefinesRules: false,
  successStateAvailable: false,
  permissionNamesMayBeInferred: false,
  restrictedConfigurationRequiresApprovedPermissions: true,
  restrictedConfigurationRequiresDualControl: true,
});

export function mayRenderLoyaltyConfiguration(input: {
  readonly moduleActivated: boolean;
  readonly effectivePermissionGranted: boolean;
  readonly dualControlPolicyApproved: boolean;
  readonly openApiAvailable: boolean;
}): boolean {
  return (
    input.moduleActivated &&
    input.effectivePermissionGranted &&
    input.dualControlPolicyApproved &&
    input.openApiAvailable
  );
}

export function mayShowLoyaltyDemoUnavailableState(input: {
  readonly production: boolean;
  readonly demoFlag: boolean;
}): boolean {
  return !input.production && input.demoFlag;
}

export function loyaltySettingsQueryKey(scope: CurrentScope) {
  return [
    "loyalty",
    "settings",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export function mayActivateLoyaltySettings(input: {
  readonly featureFlag: boolean;
  readonly productDecisionApproved: boolean;
  readonly backendModuleActive: boolean;
  readonly permissionsDefined: boolean;
  readonly openApiAvailable: boolean;
}): boolean {
  return (
    input.featureFlag &&
    input.productDecisionApproved &&
    input.backendModuleActive &&
    input.permissionsDefined &&
    input.openApiAvailable
  );
}
