import type { CurrentScope } from "@shared/scope/current-scope";

/**
 * The KB requires a dedicated termination permission, but the implemented
 * backend/OpenAPI does not define one. Keep it null so the UI fails closed.
 */
export const terminationWorkflowPermissions = Object.freeze({
  termination: null,
  accessDisable: "security.user.manage",
});

export const terminationWorkflowContract = Object.freeze({
  employeeRead: "GET /api/v1/hr/employees/{employeeId}",
  termination: null,
  approvals: null,
  accessDisable: null,
  sessionRevocation: null,
  handoff: null,
  auditReference: null,
});

export interface TerminationWorkflowViewModel {
  readonly employeeId: string;
  readonly contractStatus: "partial";
  readonly actionable: false;
}

export function unavailableTerminationWorkflow(
  employeeId: string,
): TerminationWorkflowViewModel {
  return Object.freeze({
    employeeId,
    contractStatus: "partial",
    actionable: false,
  });
}

export function terminationWorkflowAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayEnter: false,
    mayTerminate: false,
    mayDisableAccess: permissions.has(
      terminationWorkflowPermissions.accessDisable,
    ),
    mayCompleteWorkflow: false,
  });
}

export function terminationWorkflowQueryKey(
  employeeId: string,
  scope: CurrentScope,
) {
  return [
    "hr",
    "termination-workflow",
    employeeId,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export const terminationWorkflowScopePolicy = Object.freeze({
  backendAuthorizationFinal: true,
  employeeTargetScopeRequired: true,
  cancelInFlightOnChange: true,
  clearDraftOnChange: true,
  clearQueriesOnChange: true,
  closeSensitiveViewOnChange: true,
  returnToPath: "/hr/employees",
  persistentCache: false,
});

export const terminationWorkflowRoutePolicy = Object.freeze({
  featureFlag: "terminationWorkflow",
  defaultEnabled: false,
  navigationEntry: false,
  directRefresh: true,
  uuidOnlyEmployeeId: true,
  lazy: true,
  prefetchWhileDisabled: false,
  apiActivityWhileDisabled: false,
});

export const terminationWorkflowResponsivePolicy = Object.freeze({
  desktop: "summary-and-policy-aside",
  tablet: "stacked-summary-and-policy",
  mobile: "single-column-equivalent-content",
  hoverOnlyBehavior: false,
  equivalentFieldsAndActions: true,
  minimumTouchTargetPx: 44,
});

export const terminationWorkflowDisplayPolicy = Object.freeze({
  localeSource: "application-and-backend-meta",
  directionSource: "application-and-backend-meta",
  identifiers: "bdi",
  instantTimezone: "Asia/Riyadh",
  instantSource: "backend-only-not-applicable-until-contract",
  dateOnlyTimezoneConversion: false,
  moneySource: "backend-exact-values-only-not-applicable",
  currencySource: "backend-code-only-not-applicable",
  clientFinancialCalculations: false,
});

export const terminationWorkflowPrivacyPolicy = Object.freeze({
  employeeIdInPath: "required-route-identifier-only",
  queryParameters: false,
  sensitivePayloadsInUrl: false,
  persistentStorage: false,
  persistentQueryCache: false,
  logPayloads: false,
  analyticsPayloads: false,
  screenshotsContainEmployeeData: false,
  fixturesContainRealPersonalData: false,
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
  ],
});

export const terminationWorkflowDomainRequirements = Object.freeze({
  states: "server-enum-required-but-absent",
  reason: "server-taxonomy-required-but-absent",
  effectiveDateTime: "server-policy-required-but-absent",
  documentChecklist: "server-projection-required-but-absent",
  accessDisableTiming: "server-policy-required-but-absent",
  assetReturn: "server-checklist-required-but-absent",
  openRequestChecks: "server-blockers-required-but-absent",
  approvals: "server-workflow-required-but-absent",
  retentionEffects: "approved-policy-required-but-absent",
});

export const terminationWorkflowMutationPolicy = Object.freeze({
  owner: "server",
  endpoint: "required-but-absent",
  browserCallChain: false,
  idempotencyKey: "required",
  optimisticVersion: "required",
  auditReference: "required",
  duplicateSubmission: false,
  retry: "explicit-after-latest-state-only",
});

export const terminationWorkflowRevocationPolicy = Object.freeze({
  futureDated: "server-scheduled-required-but-absent",
  immediate: "server-atomic-required-but-absent",
  accessDisable: "workflow-coordinated",
  sessionRevocation: "workflow-coordinated",
  browserTimersAuthoritative: false,
  securityUserManageAuthorizesTermination: false,
});

export const terminationWorkflowBlockerPolicy = Object.freeze({
  source: "server",
  unresolvedBlockersVisible: true,
  clientInferredBlockers: false,
  completionBlockedWhenUnresolved: true,
  irreversibleConfirmation: true,
  confirmationIncludesServerSummary: true,
  typedReasonWhenRequiredByServer: true,
});

export const terminationWorkflowHistoryRetentionPolicy = Object.freeze({
  historyOwner: "server",
  preserveEmployeeHistory: true,
  destructiveEmployeeDelete: false,
  immutableTerminationTimeline: "required-but-absent",
  auditReference: "required-but-absent",
  retentionPolicy: "approved-policy-required-but-absent",
  browserRetentionAuthority: false,
  browserPersistentCopy: false,
});

export const terminationWorkflowActivationGate = Object.freeze({
  featureFlag: "terminationWorkflow",
  defaultEnabled: false,
  navigationEntry: false,
  prefetch: false,
  apiActivityWhileDisabled: false,
  mutationWhileDisabled: false,
  functionalScreenWhileDisabled: false,
  requiresAcceptedDecision: "ADR-037",
  requiresProductDecision: "P0D-012",
  requiresBackendWorkflow: "IFM-BE-033",
  requiresFrozenOpenApi: true,
  requiresExternalSignOffs: true,
});

export type TerminationWorkflowState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "filtered-empty"
        | "permission-limited"
        | "not-found"
        | "validation"
        | "conflict"
        | "stale-version"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "disabled"
        | "submitting"
        | "contract-unavailable";
    }
  | {
      readonly kind: "success";
      readonly data: TerminationWorkflowViewModel;
    };
