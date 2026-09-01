import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { parseServerAllowedActions } from "@shared/actions/server-actions";

export const complaintPermissions = Object.freeze({
  read: Permission.ComplaintRead,
  manage: Permission.ComplaintManage,
});

export const complaintPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  urlPayloadsAllowed: false,
  logPayloadsAllowed: false,
  analyticsPayloadsAllowed: false,
  screenshotsOrFixturesMayContainRealData: false,
  clearOnLogoutOrScopeChange: true,
});

export const complaintDisplayPolicy = Object.freeze({
  timeZone: "Asia/Riyadh",
  bidiIsolation: true,
  currency: "not-applicable-no-money-field",
});

export function complaintAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(complaintPermissions.read),
    mayManage: permissions.has(complaintPermissions.manage),
  });
}

export const complaintCategories = Object.freeze([
  "FOOD_QUALITY",
  "ORDER_ACCURACY",
  "DELIVERY",
  "SERVICE",
  "PAYMENT",
  "REFUND",
  "OTHER",
] as const);
export const complaintStatuses = Object.freeze([
  "OPEN",
  "IN_REVIEW",
  "WAITING_CUSTOMER",
  "RESOLVED",
  "REJECTED",
  "CLOSED",
] as const);
export const complaintPriorities = Object.freeze([
  "HIGH",
  "MEDIUM",
  "NORMAL",
  "LOW",
] as const);
export const complaintActions = Object.freeze([
  "ASSIGN",
  "UNASSIGN",
  "REPLY",
  "RESOLVE",
  "REJECT",
  "CLOSE",
  "REOPEN",
] as const);
export const complaintScanStatuses = Object.freeze([
  "PENDING",
  "CLEAN",
  "INFECTED",
  "FAILED",
] as const);
export const complaintFileStatuses = Object.freeze([
  "PENDING",
  "ACTIVE",
  "QUARANTINED",
  "REJECTED",
  "DELETED",
] as const);

export type ComplaintCategory = (typeof complaintCategories)[number];
export type ComplaintStatus = (typeof complaintStatuses)[number];
export type ComplaintQueueStatus = ComplaintStatus | "OPERATIONAL";
export type ComplaintPriority = (typeof complaintPriorities)[number];
export type ComplaintAction = (typeof complaintActions)[number];
export type ComplaintScanStatus = (typeof complaintScanStatuses)[number];
export type ComplaintFileStatus = (typeof complaintFileStatuses)[number];

export function permittedComplaintActions(
  serverValidActions: readonly ComplaintAction[],
  mayManage: boolean,
): readonly ComplaintAction[] {
  if (!mayManage) return Object.freeze([]);
  return Object.freeze(
    complaintActions.filter((action) => serverValidActions.includes(action)),
  );
}

export interface ComplaintSummary {
  readonly id: string;
  readonly customerId: string | null;
  readonly orderId: string | null;
  readonly brandId: string;
  readonly category: ComplaintCategory;
  readonly subject: string;
  readonly descriptionSnippet: string;
  readonly status: ComplaintStatus;
  readonly priority: ComplaintPriority;
  readonly assignedTo: string | null;
  readonly createdAt: UtcInstant;
  readonly closedAt: UtcInstant | null;
  readonly validActions: readonly ComplaintAction[];
}

export interface ComplaintAttachment {
  readonly id: string;
  readonly fileAssetId: string;
  readonly filename: string;
  readonly contentType:
    "image/jpeg" | "image/png" | "image/webp" | "application/pdf";
  readonly sizeBytes: number;
  readonly createdAt: UtcInstant;
  readonly scanStatus: ComplaintScanStatus;
  readonly fileStatus: ComplaintFileStatus;
  readonly downloadable: boolean;
}

export interface ComplaintMessage {
  readonly id: string;
  readonly authorUserId: string;
  readonly body: string;
  readonly customerVisible: boolean;
  readonly createdAt: UtcInstant;
}

export interface ComplaintStatusHistoryEntry {
  readonly id: string;
  readonly fromStatus: ComplaintStatus;
  readonly toStatus: ComplaintStatus;
  readonly changedBy: string | null;
  readonly reason: string | null;
  readonly changedAt: UtcInstant;
}

export interface ComplaintDetail extends ComplaintSummary {
  readonly customerName: string | null;
  readonly customerEmail: string | null;
  readonly customerPhone: string | null;
  readonly description: string;
  readonly messages: readonly ComplaintMessage[];
  readonly statusHistory: readonly ComplaintStatusHistoryEntry[];
  readonly attachments: readonly ComplaintAttachment[];
}

export type ComplaintsState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | {
      readonly kind: "success";
      readonly complaints: readonly ComplaintSummary[];
    };

export interface ComplaintQueueFilters {
  readonly brandId: string | null;
  readonly customerId: string | null;
  readonly status: ComplaintQueueStatus | null;
  readonly category: ComplaintCategory | null;
  readonly assignedTo: string | null;
  readonly createdFrom: string | null;
  readonly createdTo: string | null;
  readonly page: number;
  readonly size: number;
}

export const defaultComplaintQueueFilters: ComplaintQueueFilters =
  Object.freeze({
    brandId: null,
    customerId: null,
    status: "OPERATIONAL",
    category: null,
    assignedTo: null,
    createdFrom: null,
    createdTo: null,
    page: 0,
    size: 25,
  });

export interface ComplaintQueuePage {
  readonly complaints: readonly ComplaintSummary[];
  readonly page: number;
  readonly size: number;
  readonly totalElements: number;
  readonly totalPages: number;
}

export function adaptComplaintQueuePage(value: unknown): ComplaintQueuePage {
  if (!isRecord(value) || !Array.isArray(value["content"])) {
    throw new Error("Invalid complaint page");
  }
  const size = nonNegativeInteger(value, "size");
  if (size < 1 || size > 100) throw new Error("Invalid complaint page size");
  return Object.freeze({
    complaints: Object.freeze(value["content"].map(adaptComplaintSummary)),
    page: nonNegativeInteger(value, "page"),
    size,
    totalElements: nonNegativeInteger(value, "totalElements"),
    totalPages: nonNegativeInteger(value, "totalPages"),
  });
}

export function adaptComplaintSummary(value: unknown): ComplaintSummary {
  if (!isRecord(value)) throw new Error("Invalid complaint response");
  if ("description" in value && value["descriptionSnippet"] == null) {
    throw new Error("Invalid descriptionSnippet");
  }
  return Object.freeze({
    id: requiredUuid(value["id"], "id"),
    customerId: optionalUuid(value["customerId"], "customerId"),
    orderId: optionalUuid(value["orderId"], "orderId"),
    brandId: requiredUuid(value["brandId"], "brandId"),
    category: requiredEnum(value["category"], complaintCategories, "category"),
    subject: requiredText(value["subject"], "subject"),
    descriptionSnippet: requiredText(
      value["descriptionSnippet"],
      "descriptionSnippet",
    ),
    status: requiredEnum(value["status"], complaintStatuses, "status"),
    priority: requiredEnum(value["priority"], complaintPriorities, "priority"),
    assignedTo: optionalUuid(value["assignedTo"], "assignedTo"),
    createdAt: parseUtcInstant(value["createdAt"]),
    closedAt:
      value["closedAt"] == null ? null : parseUtcInstant(value["closedAt"]),
    validActions: parseServerAllowedActions(
      value["validActions"],
      complaintActions,
      "Complaint validActions",
    ),
  });
}

export function adaptComplaintDetail(value: unknown): ComplaintDetail {
  const summary = adaptComplaintSummary({
    ...(isRecord(value) ? value : {}),
    descriptionSnippet:
      isRecord(value) && typeof value["descriptionSnippet"] === "string"
        ? value["descriptionSnippet"]
        : isRecord(value) && typeof value["description"] === "string"
          ? value["description"].slice(0, 80)
          : undefined,
  });
  if (!isRecord(value) || !Array.isArray(value["attachments"])) {
    throw new Error("Invalid complaint attachments");
  }
  if (!Array.isArray(value["messages"])) {
    throw new Error("Invalid complaint messages");
  }
  if (!Array.isArray(value["statusHistory"])) {
    throw new Error("Invalid complaint status history");
  }
  return Object.freeze({
    ...summary,
    customerName: optionalText(value["customerName"], "customerName"),
    customerEmail: optionalText(value["customerEmail"], "customerEmail"),
    customerPhone: optionalText(value["customerPhone"], "customerPhone"),
    description: requiredText(value["description"], "description"),
    messages: Object.freeze(value["messages"].map(adaptComplaintMessage)),
    statusHistory: Object.freeze(
      value["statusHistory"].map(adaptComplaintStatusHistory),
    ),
    attachments: Object.freeze(
      value["attachments"].map(adaptComplaintAttachment),
    ),
  });
}

function adaptComplaintMessage(value: unknown): ComplaintMessage {
  if (!isRecord(value)) throw new Error("Invalid complaint message");
  return Object.freeze({
    id: requiredUuid(value["id"], "message id"),
    authorUserId: requiredUuid(value["authorUserId"], "message authorUserId"),
    body: requiredText(value["body"], "message body"),
    customerVisible: requiredBoolean(
      value["customerVisible"],
      "message customerVisible",
    ),
    createdAt: parseUtcInstant(value["createdAt"]),
  });
}

function adaptComplaintStatusHistory(
  value: unknown,
): ComplaintStatusHistoryEntry {
  if (!isRecord(value)) throw new Error("Invalid complaint status history");
  return Object.freeze({
    id: requiredUuid(value["id"], "history id"),
    fromStatus: requiredEnum(
      value["fromStatus"],
      complaintStatuses,
      "history fromStatus",
    ),
    toStatus: requiredEnum(
      value["toStatus"],
      complaintStatuses,
      "history toStatus",
    ),
    changedBy: optionalUuid(value["changedBy"], "history changedBy"),
    reason:
      value["reason"] == null
        ? null
        : requiredText(value["reason"], "history reason"),
    changedAt: parseUtcInstant(value["changedAt"]),
  });
}

function adaptComplaintAttachment(value: unknown): ComplaintAttachment {
  if (!isRecord(value)) throw new Error("Invalid complaint attachment");
  const contentType = requiredText(
    value["contentType"],
    "attachment contentType",
  );
  if (
    !["image/jpeg", "image/png", "image/webp", "application/pdf"].includes(
      contentType,
    )
  ) {
    throw new Error("Invalid attachment contentType");
  }
  const sizeBytes = value["sizeBytes"];
  if (
    typeof sizeBytes !== "number" ||
    !Number.isSafeInteger(sizeBytes) ||
    sizeBytes <= 0
  ) {
    throw new Error("Invalid attachment sizeBytes");
  }
  return Object.freeze({
    id: requiredUuid(value["id"], "attachment id"),
    fileAssetId: requiredUuid(value["fileAssetId"], "attachment fileAssetId"),
    filename: requiredText(value["filename"], "attachment filename"),
    contentType: contentType as ComplaintAttachment["contentType"],
    sizeBytes,
    createdAt: parseUtcInstant(value["createdAt"]),
    scanStatus: requiredEnum(
      value["scanStatus"],
      complaintScanStatuses,
      "attachment scanStatus",
    ),
    fileStatus: requiredEnum(
      value["fileStatus"],
      complaintFileStatuses,
      "attachment fileStatus",
    ),
    downloadable: requiredBoolean(
      value["downloadable"],
      "attachment downloadable",
    ),
  });
}

export function complaintsQueryKey(scope: CurrentScope) {
  return [
    "complaints",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}
function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}
function requiredText(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}
function optionalText(value: unknown, field: string): string | null {
  return value == null ? null : requiredText(value, field);
}
function requiredUuid(value: unknown, field: string): string {
  const text = requiredText(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu.test(
      text,
    )
  )
    throw new Error(`Invalid ${field}`);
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
function requiredBoolean(value: unknown, field: string): boolean {
  if (typeof value !== "boolean") throw new Error(`Invalid ${field}`);
  return value;
}

function nonNegativeInteger(
  value: Record<string, unknown>,
  field: string,
): number {
  const candidate = value[field];
  if (
    typeof candidate !== "number" ||
    !Number.isSafeInteger(candidate) ||
    candidate < 0
  ) {
    throw new Error(`Invalid ${field}`);
  }
  return candidate;
}
