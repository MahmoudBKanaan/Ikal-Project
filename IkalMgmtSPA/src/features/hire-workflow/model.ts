import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { CurrentScope } from "@shared/scope/current-scope";
import type {
  EmployeeCreationCommand,
  EmployeeCreationOrchestrationResult,
} from "@features/employee-form/orchestration";

export const onboardingActions = [
  "ACCEPT_APPLICATION",
  "START",
  "CREATE_EMPLOYEE",
  "VERIFY_DOCUMENTS",
  "PROVISION_ACCESS",
  "ACTIVATE",
  "CANCEL",
] as const;
export type OnboardingAction = (typeof onboardingActions)[number];

export interface OnboardingChecklistEntry {
  readonly key: string;
  readonly owner: string;
  readonly status: "PENDING" | "COMPLETED";
}

export interface HireCase {
  readonly id: string;
  readonly applicationId: string | null;
  readonly employeeId: string | null;
  readonly ownerUserId: string | null;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly notes: string | null;
  readonly status: "DRAFT" | "IN_PROGRESS" | "READY" | "ACTIVE" | "CANCELLED";
  readonly applicationAccepted: boolean;
  readonly documentsVerified: boolean;
  readonly accessProvisioned: boolean;
  readonly activatedAt: UtcInstant | null;
  readonly allowedActions: readonly OnboardingAction[];
  readonly checklist: readonly OnboardingChecklistEntry[];
}

export interface OnboardingOrchestrationResult {
  readonly onboarding: HireCase;
  readonly employeeCreation: EmployeeCreationOrchestrationResult;
}

export const hireWorkflowPermissions = Object.freeze({
  manage: Permission.HrEmployeeManage,
  acceptApplication: Permission.RecruitmentApplicationManage,
  account: Permission.SecurityUserManage,
  scopes: Permission.SecurityScopeManage,
  documents: Permission.HrEmployeeSensitiveUpdate,
});

export const hireWorkflowContract = Object.freeze({
  queue: generatedOperationDescriptor("listOnboardingCases"),
  detail: generatedOperationDescriptor("getOnboardingCase"),
  create: generatedOperationDescriptor("createOnboardingCase"),
  acceptApplication: generatedOperationDescriptor(
    "acceptOnboardingApplication",
  ),
  employeeOrchestration: generatedOperationDescriptor(
    "orchestrateOnboardingEmployee",
  ),
  action: generatedOperationDescriptor("executeOnboardingAction"),
  actionAuthority: "server-response-allowedActions",
  checklistAuthority: "server-response-with-owner",
});

export function hireWorkflowAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayEnter: permissions.has(hireWorkflowPermissions.manage),
    mayAcceptApplication: permissions.has(
      hireWorkflowPermissions.acceptApplication,
    ),
    mayProvisionAccount: permissions.has(hireWorkflowPermissions.account),
    mayAssignScope: permissions.has(hireWorkflowPermissions.scopes),
    mayRegisterDocuments: permissions.has(hireWorkflowPermissions.documents),
  });
}

export function adaptHireCase(value: unknown): HireCase {
  const data = record(value, "onboarding case");
  return Object.freeze({
    id: uuid(data["id"], "id"),
    applicationId: optionalUuid(data["applicationId"], "applicationId"),
    employeeId: optionalUuid(data["employeeId"], "employeeId"),
    ownerUserId: optionalUuid(data["ownerUserId"], "ownerUserId"),
    nameEn: text(data["nameEn"], "nameEn"),
    nameAr: text(data["nameAr"], "nameAr"),
    notes: optionalText(data["notes"], "notes"),
    status: enumValue(
      data["status"],
      ["DRAFT", "IN_PROGRESS", "READY", "ACTIVE", "CANCELLED"] as const,
      "status",
    ),
    applicationAccepted: boolean(
      data["applicationAccepted"],
      "applicationAccepted",
    ),
    documentsVerified: boolean(data["documentsVerified"], "documentsVerified"),
    accessProvisioned: boolean(data["accessProvisioned"], "accessProvisioned"),
    activatedAt:
      data["activatedAt"] == null ? null : parseUtcInstant(data["activatedAt"]),
    allowedActions: array(data["allowedActions"], "allowedActions").map(
      (action) => enumValue(action, onboardingActions, "allowedAction"),
    ),
    checklist: array(data["checklist"], "checklist").map((item) => {
      const entry = record(item, "checklist item");
      return Object.freeze({
        key: text(entry["key"], "checklist.key"),
        owner: text(entry["owner"], "checklist.owner"),
        status: enumValue(
          entry["status"],
          ["PENDING", "COMPLETED"] as const,
          "checklist.status",
        ),
      });
    }),
  });
}

export function adaptHireCaseList(value: unknown): readonly HireCase[] {
  return Object.freeze(
    array(collectionContent(value), "onboarding cases").map(adaptHireCase),
  );
}

export function actionIsExecutable(
  item: HireCase,
  action: OnboardingAction,
  permissions: ReadonlySet<string>,
): boolean {
  if (!item.allowedActions.includes(action)) return false;
  if (action === "ACCEPT_APPLICATION") {
    return permissions.has(hireWorkflowPermissions.acceptApplication);
  }
  if (action === "CREATE_EMPLOYEE") {
    return permissions.has(hireWorkflowPermissions.manage);
  }
  return permissions.has(hireWorkflowPermissions.manage);
}

export function hireWorkflowQueryKey(
  scope: CurrentScope,
  view: "queue" | "create" | "detail",
  onboardingId: string | null,
  accessSignature: string,
) {
  return [
    "hr",
    "onboarding",
    view,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    onboardingId,
    accessSignature,
  ] as const;
}

export const hireWorkflowProgressPolicy = Object.freeze({
  owner: "server",
  browserTransaction: false,
  allowedActions: "server-only",
  checklistOwnership: "server-only",
  retryKey: "stable-per-case-action-until-success",
  partialFailure: "resume-same-employee",
  duplicateCreation: "receipt-plus-existing-resource-detection",
  automaticBrowserRollback: false,
});

export const hireWorkflowScopePolicy = Object.freeze({
  cancelInFlightOnChange: true,
  clearDraftOnChange: true,
  clearQueriesOnChange: true,
  persistentCache: false,
});

export const hireWorkflowPrivacyPolicy = Object.freeze({
  persistentStorage: false,
  persistentQueryCache: false,
  signedUrls: false,
  logPayloads: false,
  clearOn: ["route-exit", "logout", "permission-loss", "scope-change"],
});

export type HireWorkflowState =
  | {
      readonly kind:
        | "loading"
        | "permission-limited"
        | "not-found"
        | "validation"
        | "conflict"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "submitting";
    }
  | { readonly kind: "queue"; readonly cases: readonly HireCase[] }
  | { readonly kind: "create" }
  | {
      readonly kind: "detail";
      readonly item: HireCase;
      readonly orchestration: EmployeeCreationOrchestrationResult | null;
    };

export type { EmployeeCreationCommand };

function record(value: unknown, field: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new Error(`Invalid ${field}`);
  return value as Record<string, unknown>;
}
function array(value: unknown, field: string): readonly unknown[] {
  if (!Array.isArray(value)) throw new Error(`Invalid ${field}`);
  return value;
}
function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}
function optionalText(value: unknown, field: string): string | null {
  return value == null ? null : text(value, field);
}
function boolean(value: unknown, field: string): boolean {
  if (typeof value !== "boolean") throw new Error(`Invalid ${field}`);
  return value;
}
function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      result,
    )
  )
    throw new Error(`Invalid ${field}`);
  return result;
}
function optionalUuid(value: unknown, field: string): string | null {
  return value == null ? null : uuid(value, field);
}
function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}
