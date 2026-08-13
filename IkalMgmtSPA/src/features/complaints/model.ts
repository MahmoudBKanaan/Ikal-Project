import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";

export const complaintPermissions = Object.freeze({
  read: "complaint.read",
  manage: "complaint.manage",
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
export type ComplaintCategory = (typeof complaintCategories)[number];
export type ComplaintStatus = (typeof complaintStatuses)[number];

export interface ComplaintSummary {
  readonly id: string;
  readonly customerId: string | null;
  readonly orderId: string | null;
  readonly brandId: string;
  readonly category: ComplaintCategory;
  readonly subject: string;
  readonly description: string;
  readonly status: ComplaintStatus;
  readonly assignedTo: string | null;
  readonly createdAt: UtcInstant;
  readonly closedAt: UtcInstant | null;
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
  readonly status: ComplaintStatus | null;
  readonly category: ComplaintCategory | null;
  readonly assignedTo: string | null;
  readonly page: number;
  readonly size: number;
}

export const defaultComplaintQueueFilters: ComplaintQueueFilters =
  Object.freeze({
    brandId: null,
    status: null,
    category: null,
    assignedTo: null,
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
  return Object.freeze({
    id: requiredUuid(value["id"], "id"),
    customerId: optionalUuid(value["customerId"], "customerId"),
    orderId: optionalUuid(value["orderId"], "orderId"),
    brandId: requiredUuid(value["brandId"], "brandId"),
    category: requiredEnum(value["category"], complaintCategories, "category"),
    subject: requiredText(value["subject"], "subject"),
    description: requiredText(value["description"], "description"),
    status: requiredEnum(value["status"], complaintStatuses, "status"),
    assignedTo: optionalUuid(value["assignedTo"], "assignedTo"),
    createdAt: parseUtcInstant(value["createdAt"]),
    closedAt:
      value["closedAt"] == null ? null : parseUtcInstant(value["closedAt"]),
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
function requiredUuid(value: unknown, field: string): string {
  const text = requiredText(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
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
