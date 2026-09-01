import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { isCanonicalPostgresUuid } from "@shared/api/adapters/postgres-uuid";

export const hrRequestPermissions = Object.freeze({
  read: Permission.HrRequestRead,
  manage: Permission.HrRequestManage,
});

export const hrRequestOperations = Object.freeze({
  list: generatedOperationDescriptor("searchHRRequests"),
  detail: generatedOperationDescriptor("getHRRequest"),
  message: generatedOperationDescriptor("createHRRequestMessage"),
  approve: generatedOperationDescriptor("approveHRRequest"),
  reject: generatedOperationDescriptor("rejectHRRequest"),
  submitOwn: generatedOperationDescriptor("submitOwnHRRequest"),
});

export const hrRequestTypes = Object.freeze([
  "ANNUAL_LEAVE",
  "SICK_LEAVE",
  "UNPAID_LEAVE",
  "EMPLOYMENT_LETTER",
  "SALARY_CERTIFICATE",
  "DOCUMENT_REQUEST",
  "OTHER",
] as const);

export const hrRequestStatuses = Object.freeze([
  "PENDING",
  "APPROVED",
  "REJECTED",
  "CANCELLED",
] as const);

export type HrRequestType = (typeof hrRequestTypes)[number];
export type HrRequestStatus = (typeof hrRequestStatuses)[number];

export interface HrRequestViewModel {
  readonly id: string;
  readonly employeeId: string;
  readonly type: HrRequestType;
  readonly title: string;
  readonly description: string;
  readonly status: HrRequestStatus;
  readonly reviewedBy: string | null;
  readonly createdAt: UtcInstant;
  readonly reviewedAt: UtcInstant | null;
}

export function adaptHrRequest(value: unknown): HrRequestViewModel {
  if (!isRecord(value)) throw new Error("Invalid HR request response");
  return Object.freeze({
    id: requiredUuid(value["id"], "id"),
    employeeId: requiredUuid(value["employeeId"], "employeeId"),
    type: requiredEnum(value["type"], hrRequestTypes, "type"),
    title: requiredText(value["title"], "title"),
    description: requiredText(value["description"], "description"),
    status: requiredEnum(value["status"], hrRequestStatuses, "status"),
    reviewedBy: optionalUuid(value["reviewedBy"], "reviewedBy"),
    createdAt: parseUtcInstant(value["createdAt"]),
    reviewedAt:
      value["reviewedAt"] == null ? null : parseUtcInstant(value["reviewedAt"]),
  });
}

export function adaptHrRequestList(
  value: unknown,
): readonly HrRequestViewModel[] {
  if (!Array.isArray(value)) throw new Error("Invalid HR request list");
  return Object.freeze(value.map(adaptHrRequest));
}

export interface HrRequestDetailViewModel {
  readonly request: HrRequestViewModel;
  readonly employee: {
    readonly id: string;
    readonly employeeNumber: string;
    readonly fullNameEn: string;
    readonly fullNameAr: string;
  };
  readonly requester: {
    readonly userId: string | null;
    readonly displayName: string;
    readonly userType: string;
  };
  readonly messages: readonly {
    readonly id: string;
    readonly authorUserId: string;
    readonly body: string;
    readonly createdAt: UtcInstant;
  }[];
  readonly history: readonly {
    readonly id: string;
    readonly fromStatus: HrRequestStatus | null;
    readonly toStatus: HrRequestStatus;
    readonly eventType: string;
    readonly actorUserId: string;
    readonly reason: string;
    readonly occurredAt: UtcInstant;
  }[];
}

export function adaptHrRequestDetail(value: unknown): HrRequestDetailViewModel {
  if (
    !isRecord(value) ||
    !isRecord(value["employee"]) ||
    !isRecord(value["requester"]) ||
    !Array.isArray(value["messages"]) ||
    !Array.isArray(value["history"])
  )
    throw new Error("Invalid HR request detail");
  const employee = value["employee"];
  const requester = value["requester"];
  return Object.freeze({
    request: adaptHrRequest(value["request"]),
    employee: Object.freeze({
      id: requiredUuid(employee["id"], "employee.id"),
      employeeNumber: requiredText(
        employee["employeeNumber"],
        "employee.employeeNumber",
      ),
      fullNameEn: requiredText(employee["fullNameEn"], "employee.fullNameEn"),
      fullNameAr: requiredText(employee["fullNameAr"], "employee.fullNameAr"),
    }),
    requester: Object.freeze({
      userId: optionalUuid(requester["userId"], "requester.userId"),
      displayName: requiredText(
        requester["displayName"],
        "requester.displayName",
      ),
      userType: requiredText(requester["userType"], "requester.userType"),
    }),
    messages: Object.freeze(
      value["messages"].map((item) => {
        if (!isRecord(item)) throw new Error("Invalid HR request message");
        return Object.freeze({
          id: requiredUuid(item["id"], "message.id"),
          authorUserId: requiredUuid(
            item["authorUserId"],
            "message.authorUserId",
          ),
          body: requiredText(item["body"], "message.body"),
          createdAt: parseUtcInstant(item["createdAt"]),
        });
      }),
    ),
    history: Object.freeze(
      value["history"].map((item) => {
        if (!isRecord(item)) throw new Error("Invalid HR request history");
        return Object.freeze({
          id: requiredUuid(item["id"], "history.id"),
          fromStatus:
            item["fromStatus"] == null
              ? null
              : requiredEnum(
                  item["fromStatus"],
                  hrRequestStatuses,
                  "history.fromStatus",
                ),
          toStatus: requiredEnum(
            item["toStatus"],
            hrRequestStatuses,
            "history.toStatus",
          ),
          eventType: requiredText(item["eventType"], "history.eventType"),
          actorUserId: requiredUuid(item["actorUserId"], "history.actorUserId"),
          reason: requiredText(item["reason"], "history.reason"),
          occurredAt: parseUtcInstant(item["occurredAt"]),
        });
      }),
    ),
  });
}

export function hrRequestAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(hrRequestPermissions.read),
    mayManage: permissions.has(hrRequestPermissions.manage),
  });
}

export function hrRequestsQueryKey(
  scope: CurrentScope,
  filters: {
    readonly employeeId: string | null;
    readonly status: HrRequestStatus | null;
  },
) {
  return [
    "hr",
    "requests",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    filters.employeeId,
    filters.status,
  ] as const;
}

export const hrRequestsScopePolicy = Object.freeze({
  implementedBackendScope: "company",
  frontendCacheIncludesAllFiveScopes: true,
  backendAuthorizationFinal: true,
  cancelInFlightOnChange: true,
  clearQueriesOnChange: true,
  closeSensitiveDetailOnChange: true,
  persistentCache: false,
});

export const hrRequestsDisplayPolicy = Object.freeze({
  desktop: "table",
  tablet: "compact-table",
  mobile: "cards",
  equivalentFieldsAndActions: true,
  hoverOnlyBehavior: false,
  identifiers: "bdi",
  timeZone: "Asia/Riyadh",
  money: "not-applicable-no-backend-money-field",
  clientFinancialCalculations: false,
});

export const hrRequestsPrivacyPolicy = Object.freeze({
  titleAndDescriptionSensitive: true,
  filterTextInUrl: false,
  persistentStorage: false,
  persistentQueryCache: false,
  logs: false,
  analytics: false,
  realDataFixturesOrScreenshots: false,
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
  ],
});

export const hrRequestQueueContract = Object.freeze({
  type: "implemented",
  employeeId: "implemented",
  brand: "absent",
  outlet: "absent",
  submittedAt: "implemented-as-createdAt",
  status: "implemented",
  assignee: "absent",
  employeeFilter: "implemented",
  statusFilter: "implemented",
  typeFilter: "absent",
  brandFilter: "absent",
  outletFilter: "absent",
  assigneeFilter: "absent",
  detail: "implemented",
  conversation: "implemented",
  history: "implemented",
  immutableTimeline: "implemented",
  pagination: "absent-unbounded-list",
});

export const hrRequestDecisionPolicy = Object.freeze({
  approveEndpoint: generatedOperationDescriptor("approveHRRequest"),
  rejectEndpoint: generatedOperationDescriptor("rejectHRRequest"),
  permission: Permission.HrRequestManage,
  eligibleServerStatus: "PENDING",
  confirmationRequired: true,
  approveReason: "required",
  rejectReason: "required",
  reply: "dedicated-message-contract",
  backendAuthorizationFinal: true,
  backendStateFinal: true,
  staleConflictMustReload: true,
  immutableAuditEvent: "backend-owned",
});

export const hrRequestExtendedContract = Object.freeze({
  assignment: "required-if-in-scope-but-absent",
  reply: "implemented-dedicated-contract",
  employeeSelfServiceCreation: "required-if-in-scope-but-absent",
  managementMayImpersonateEmployee: false,
  browserInventedAssignment: false,
  browserInventedConversation: false,
});

export function maskedHrRequestListTitle(locale: "ar" | "en"): string {
  return locale === "ar" ? "محتوى الطلب محجوب" : "Request content restricted";
}

export function hrRequestInvalidationTargets(
  employeeId: string,
): readonly (readonly string[])[] {
  return Object.freeze([
    Object.freeze(["hr", "requests"]),
    Object.freeze(["hr", "employees", employeeId]),
    Object.freeze(["hr", "employee-detail", employeeId]),
    Object.freeze(["dashboard"]),
  ]);
}

export const hrRequestInvalidationPolicy = Object.freeze({
  trigger: "authoritative-mutation-success-only",
  approve: true,
  reject: true,
  assign: "when-contract-exists",
  reply: true,
  invalidateRequestQueue: true,
  invalidateEmployeeDetail: true,
  invalidateDashboardCounters: true,
  optimisticCounterMutation: false,
});

export const hrRequestsActivationGate = Object.freeze({
  featureFlag: "hrRequests",
  defaultEnabled: false,
  navigationEntry: false,
  prefetch: false,
  apiActivityWhileDisabled: false,
  functionalScreenWhileDisabled: false,
  requiresAcceptedDecision: "ADR-038",
  requiresBackendContracts: ["IFM-BE-034", "IFM-BE-035"],
  requiresFrozenOpenApi: true,
  requiresExternalSignOffs: true,
});

export type HrRequestsState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "filtered-empty"
        | "permission-limited"
        | "validation"
        | "conflict"
        | "stale-version"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "disabled"
        | "submitting"
        | "not-found";
    }
  | {
      readonly kind: "success";
      readonly requests: readonly HrRequestViewModel[];
    };

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function requiredText(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function requiredUuid(value: unknown, field: string): string {
  const text = requiredText(value, field);
  if (!isCanonicalPostgresUuid(text)) throw new Error(`Invalid ${field}`);
  return text;
}

function optionalUuid(value: unknown, field: string): string | null {
  return value == null ? null : requiredUuid(value, field);
}

function requiredEnum<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}
