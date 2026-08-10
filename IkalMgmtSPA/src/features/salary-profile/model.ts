import type { CurrentScope } from "@shared/scope/current-scope";

/** Payroll is quarantined: no approved OpenAPI operations, DTOs, or permissions. */
export const salaryProfileContract = null;
export const salaryProfilePermissionContract = null;

export interface SalaryProfileViewModel {
  readonly fields: readonly never[];
  readonly contractStatus: "inactive";
}

export function inactiveSalaryProfile(): SalaryProfileViewModel {
  return Object.freeze({
    fields: Object.freeze([]),
    contractStatus: "inactive",
  });
}

export function salaryProfileQueryKey(scope: CurrentScope, employeeId: string) {
  return [
    "payroll",
    "salary-profile",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    employeeId,
  ] as const;
}

export function mayAccessSalaryProfile(
  effectivePermissions: ReadonlySet<string>,
): false {
  void effectivePermissions;
  return false;
}

export const salaryProfileScopePolicy = Object.freeze({
  cancelInFlightOnChange: true,
  clearOnScopeChange: true,
  closeSensitiveViewOnChange: true,
  persistentCache: false,
});

export const salaryProfilePrivacyPolicy = Object.freeze({
  urlFields: ["employeeId"],
  persist: false,
  persistentQueryCache: false,
  logPayloads: false,
  analyticsPayloads: false,
  screenshotsContainSalaryData: false,
  fixturesContainSalaryData: false,
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
  ],
});

export const salaryProfileDisplayPolicy = Object.freeze({
  localeSource: "application-and-backend-meta",
  directionSource: "application-and-backend-meta",
  identifiers: "bidi-isolated",
  instantTimezone: "Asia/Riyadh",
  instantSource: "backend-only-not-applicable",
  moneySource: "backend-exact-decimal-only-not-applicable",
  currencySource: "backend-code-only-not-applicable",
  clientFinancialCalculations: false,
});

export const salaryProfileActivationGate = Object.freeze({
  hiddenWithoutApprovedModule: true,
  hiddenWithoutApprovedPermissions: true,
  hiddenWithoutApprovedScope: true,
  hiddenWithoutSecurityReview: true,
  navigationEntry: false,
  prefetch: false,
  apiActivity: false,
  fakeFunctionalScreen: false,
  dependency: "IFM-BE-031",
});

export const salaryProfileRequiredDecisions = Object.freeze([
  "base-salary",
  "allowances",
  "deductions",
  "payment-details",
  "effective-dates",
  "approval-workflow",
  "masking",
  "dual-control",
  "audit",
  "retention",
]);

export const salaryProfileFixturePolicy = Object.freeze({
  realBankDetails: false,
  realIbans: false,
  realAccountNumbers: false,
  salaryValues: false,
  productionScreenshots: false,
  analyticsPayloads: false,
  tests: "structural-empty-or-obviously-synthetic-only",
});

export type SalaryProfileState =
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
        | "stale-version"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "submitting"
        | "contract-unavailable";
    }
  | { readonly kind: "success"; readonly data: SalaryProfileViewModel };
