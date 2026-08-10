import type { CurrentScope } from "@shared/scope/current-scope";

export const hireWorkflowPermissions = Object.freeze({
  employeeCreate: "hr.employee.manage",
  userProvision: "security.user.manage",
  scopeAssign: "security.scope.manage",
});

export const hireWorkflowContract = Object.freeze({
  employeeCreate: "POST /api/v1/hr/employees",
  orchestration: null,
  applicationAcceptance: null,
  documents: null,
  accountProvisioning: "separate-security-operation-not-atomic",
  roleScopeAssignment: "separate-security-operations-not-atomic",
  outletAssignment: null,
  approvals: null,
  finalActivation: null,
});

export function hireWorkflowAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayEnter: permissions.has(hireWorkflowPermissions.employeeCreate),
    mayCreateEmployee: permissions.has(hireWorkflowPermissions.employeeCreate),
    mayProvisionAccount: permissions.has(hireWorkflowPermissions.userProvision),
    mayAssignScope: permissions.has(hireWorkflowPermissions.scopeAssign),
    mayCompleteWorkflow: false,
  });
}

export interface HireWorkflowViewModel {
  readonly steps: readonly never[];
  readonly contractStatus: "partial";
}

export function inactiveHireWorkflow(): HireWorkflowViewModel {
  return Object.freeze({
    steps: Object.freeze([]),
    contractStatus: "partial",
  });
}

export function hireWorkflowQueryKey(scope: CurrentScope) {
  return [
    "hr",
    "hire-workflow",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
  ] as const;
}

export const hireWorkflowScopePolicy = Object.freeze({
  cancelInFlightOnChange: true,
  clearDraftOnChange: true,
  clearQueriesOnChange: true,
  returnToPath: "/hr/employees",
  persistentCache: false,
});

export const hireWorkflowDisplayPolicy = Object.freeze({
  localeSource: "application-and-backend-meta",
  directionSource: "application-and-backend-meta",
  identifiers: "bidi-isolated-when-present",
  instantTimezone: "Asia/Riyadh",
  instantSource: "backend-only-not-applicable",
  moneySource: "backend-exact-values-only-not-applicable",
  currencySource: "backend-code-only-not-applicable",
  clientFinancialCalculations: false,
});

export const hireWorkflowPrivacyPolicy = Object.freeze({
  urlPayloads: false,
  persistentStorage: false,
  persistentQueryCache: false,
  logPayloads: false,
  analyticsPayloads: false,
  screenshotsContainApplicantOrEmployeeData: false,
  fixturesContainRealPersonalData: false,
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
  ],
});

export const hireWorkflowRequiredSteps = Object.freeze([
  "accepted-application-or-manual-hire",
  "identity",
  "documents",
  "employee-creation",
  "account-provisioning",
  "roles-and-scopes",
  "outlet-assignment",
  "approvals",
  "activation",
]);

/** Statuses and transitions are intentionally absent until IFM-BE-032 is approved. */
export const hireWorkflowStepStateContract = null;

export const hireWorkflowProgressPolicy = Object.freeze({
  owner: "server",
  browserTransaction: false,
  progressPersistence: "required-but-absent",
  blockersPersistence: "required-but-absent",
  refreshSafeResume: "required-but-absent",
  retryToken: "required-but-absent",
  optimisticVersion: "required-but-absent",
});

export const hireWorkflowRecoveryPolicy = Object.freeze({
  partialAccountFailure: "server-compensation-required-but-absent",
  partialDocumentFailure: "server-resume-required-but-absent",
  employeeCreatedAccountFailed: "server-recovery-required-but-absent",
  automaticBrowserRollback: false,
  blindRetry: false,
});

export const hireWorkflowSensitiveTransitions = Object.freeze([
  "application-acceptance",
  "identity-confirmation",
  "document-acceptance",
  "employee-creation",
  "account-provisioning",
  "role-scope-assignment",
  "outlet-assignment",
  "final-activation",
]);

export const hireWorkflowApprovalAuditPolicy = Object.freeze({
  approvalOwner: "server",
  auditOwner: "server",
  approvalContract: "required-but-absent",
  auditReferenceContract: "required-but-absent",
  actorAndTimestamp: "server-only",
  reasonWhenRequired: "server-policy",
  clientGeneratedApproval: false,
  clientGeneratedAuditRecord: false,
});

export const hireWorkflowActivationGate = Object.freeze({
  featureFlag: "hireWorkflow",
  defaultEnabled: false,
  navigationEntry: false,
  prefetch: false,
  apiActivityWhileDisabled: false,
  functionalScreenWhileDisabled: false,
  requiresOrchestration: "IFM-BE-032",
  requiresAcceptedDecision: "ADR-036",
});

export type HireWorkflowState =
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
  | { readonly kind: "success"; readonly data: HireWorkflowViewModel };
