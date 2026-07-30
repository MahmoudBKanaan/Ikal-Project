import type { CurrentScope } from "@shared/scope/current-scope";

export const offersContractStatus = Object.freeze({
  backendModule: "QUARANTINED_POST_MVP",
  permissionCodesDefined: false,
  managementOpenApiDefined: false,
  successProjectionDefined: false,
});

export const offersAuthorityPolicy = Object.freeze({
  browserCalculatesEligibility: false,
  browserCalculatesDiscountedTotals: false,
  draftPreviewRequiresServerValidation: true,
  impactSummaryRequiresServerValidation: true,
  permissionNamesMayBeInferred: false,
});

export type OffersEditorState =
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

export function offersEditorQueryKey(scope: CurrentScope) {
  return [
    "offers",
    "editor",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export function mayActivateOffersEditor(input: {
  readonly featureFlag: boolean;
  readonly backendModuleActive: boolean;
  readonly permissionsDefined: boolean;
  readonly openApiAvailable: boolean;
}): boolean {
  return (
    input.featureFlag &&
    input.backendModuleActive &&
    input.permissionsDefined &&
    input.openApiAvailable
  );
}
