import {
  backendScopeTypeByKind,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  isPermissionCode,
  Permission,
} from "@shared/permissions/permission-catalogue";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { Scope } from "@shared/scope/scope-catalogue";

export const blacklistStatuses = Object.freeze([
  "DRAFT",
  "ACTIVE",
  "EXPIRED",
  "LIFTED",
] as const);
export type BlacklistStatus = (typeof blacklistStatuses)[number];

export const blacklistReasonCodes = Object.freeze([
  "FRAUD",
  "ABUSE",
  "PAYMENT",
  "POLICY",
  "OTHER",
] as const);
export type BlacklistReasonCode = (typeof blacklistReasonCodes)[number];

export const blacklistScopeTypes = Object.freeze([
  Scope.IkalCompany,
  Scope.LegalEntity,
  Scope.Brand,
  Scope.Outlet,
  Scope.Kitchen,
  Scope.Department,
  Scope.SalesChannel,
] as const);
export type BlacklistScopeType = (typeof blacklistScopeTypes)[number];

export const blacklistActions = Object.freeze([
  "draft",
  "activate",
  "expire",
  "restore",
] as const);
export type BlacklistAction = (typeof blacklistActions)[number];

export interface BlacklistCase {
  readonly id: string;
  readonly customerId: string;
  readonly customerName: string;
  readonly customerEmail: string | null;
  readonly caseName: string;
  readonly scopeType: BlacklistScopeType;
  readonly scopeId: string;
  readonly reasonCode: BlacklistReasonCode;
  readonly reason: string;
  readonly evidence: string;
  readonly status: BlacklistStatus;
  readonly startsAt: UtcInstant | null;
  readonly endsAt: UtcInstant | null;
  readonly reviewerId: string | null;
  readonly reviewerEmail: string | null;
  readonly createdBy: string | null;
  readonly createdByEmail: string | null;
  readonly createdAt: UtcInstant | null;
  readonly version: number;
  readonly restrictsOrdering: boolean;
}

export interface BlacklistWriteInput {
  readonly customerId: string;
  readonly caseName: string;
  readonly scopeType: BlacklistScopeType;
  readonly scopeId: string;
  readonly reasonCode: BlacklistReasonCode;
  readonly reason: string;
  readonly evidence: string;
  readonly startsAt: string | null;
  readonly endsAt: string | null;
}

export interface OrderEligibilityContext {
  readonly companyId: string;
  readonly legalEntityId: string | null;
  readonly brandId: string;
  readonly outletId: string | null;
  readonly kitchenId: string | null;
  readonly salesChannelId: string;
}

export const blacklistContractStatus = Object.freeze({
  auditedDomainServiceExists: true,
  httpApiExists: true,
  responseDtoExists: true,
  openApiExists: true,
  mvpScopeApproved: true,
  routePermissionApproved: true,
});

export const blacklistPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  customerOrCaseDataAllowedInUrl: false,
  payloadsAllowedInLogsOrAnalytics: false,
  clearOnLogoutOrScopeChange: true,
  successProjectionAvailable: true,
});

export const blacklistAuthorityPolicy = Object.freeze({
  browserCalculatesFraudScore: false,
  browserCalculatesRiskScore: false,
  browserInfersEffectiveCustomerStatus: false,
  irreversibleActionRequiresConfirmation: true,
  actionRequiresReason: true,
  actionRequiresAuditAcknowledgement: true,
});

export type BlacklistViewState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "not-found" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "success"; readonly cases: readonly BlacklistCase[] };

export type BlacklistState = BlacklistViewState["kind"];

export function blacklistQueryKey(
  scope: CurrentScope,
  filters: { readonly status: string | null },
) {
  const selected = selectedExactScope(scope);
  return [
    "customers",
    "blacklist",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    selected?.type ?? null,
    selected?.id ?? null,
    filters.status,
  ] as const;
}

export function selectedExactScope(scope: CurrentScope): {
  readonly type: BlacklistScopeType;
  readonly id: string;
} | null {
  if (scope.kitchen?.id) return { type: Scope.Kitchen, id: scope.kitchen.id };
  if (scope.outlet?.id) return { type: Scope.Outlet, id: scope.outlet.id };
  if (scope.brand?.id) return { type: Scope.Brand, id: scope.brand.id };
  if (scope.legalEntity?.id)
    return { type: Scope.LegalEntity, id: scope.legalEntity.id };
  if (scope.company?.id)
    return { type: Scope.IkalCompany, id: scope.company.id };
  return null;
}

export function scopeLabel(
  scope: CurrentScope,
  type: BlacklistScopeType,
  id: string,
  locale: "ar" | "en",
): string {
  const match = (
    [
      [Scope.IkalCompany, scope.company],
      [Scope.LegalEntity, scope.legalEntity],
      [Scope.Brand, scope.brand],
      [Scope.Outlet, scope.outlet],
      [Scope.Kitchen, scope.kitchen],
    ] as const
  ).find(([candidate]) => candidate === type)?.[1];
  if (match?.id === id) {
    return locale === "ar"
      ? (match.labels?.ar ?? match.label)
      : (match.labels?.en ?? match.label);
  }
  return `${type}:${id}`;
}

export function allowedActions(
  status: BlacklistStatus,
): readonly BlacklistAction[] {
  switch (status) {
    case "DRAFT":
      return ["draft", "activate"];
    case "ACTIVE":
      return ["expire", "restore"];
    case "EXPIRED":
      return ["restore"];
    case "LIFTED":
      return [];
  }
}

export function orderContextMatchesExactScope(
  scopeType: BlacklistScopeType,
  scopeId: string,
  order: OrderEligibilityContext,
): boolean {
  switch (scopeType) {
    case Scope.IkalCompany:
      return order.companyId === scopeId;
    case Scope.LegalEntity:
      return order.legalEntityId === scopeId;
    case Scope.Brand:
      return order.brandId === scopeId;
    case Scope.Outlet:
      return order.outletId === scopeId;
    case Scope.Kitchen:
      return order.kitchenId === scopeId;
    case Scope.SalesChannel:
      return order.salesChannelId === scopeId;
    case Scope.Department:
      return false;
  }
}

export function caseRestrictsOrdering(
  blacklistCase: Pick<
    BlacklistCase,
    "status" | "scopeType" | "scopeId" | "startsAt" | "endsAt"
  >,
  order: OrderEligibilityContext,
  now: Date,
): boolean {
  if (blacklistCase.status !== "ACTIVE") return false;
  if (
    blacklistCase.startsAt !== null &&
    now.getTime() < Date.parse(blacklistCase.startsAt)
  ) {
    return false;
  }
  if (
    blacklistCase.endsAt !== null &&
    now.getTime() >= Date.parse(blacklistCase.endsAt)
  ) {
    return false;
  }
  return orderContextMatchesExactScope(
    blacklistCase.scopeType,
    blacklistCase.scopeId,
    order,
  );
}

export function maySubmitBlacklistAction(input: {
  readonly actionPermission: string | null;
  readonly effectivePermissions: ReadonlySet<string>;
  readonly confirmed: boolean;
  readonly reason: string;
  readonly auditAcknowledged: boolean;
}): boolean {
  return (
    input.actionPermission !== null &&
    isPermissionCode(input.actionPermission) &&
    input.effectivePermissions.has(input.actionPermission) &&
    input.confirmed &&
    input.reason.trim().length > 0 &&
    input.auditAcknowledged
  );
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

export const blacklistManagePermission = Permission.BlacklistManage;

export function adaptBlacklistCase(value: unknown): BlacklistCase {
  if (typeof value !== "object" || value === null) {
    throw new TypeError("Invalid blacklist case");
  }
  const record = value as Record<string, unknown>;
  const status = requiredUnion(record["status"], blacklistStatuses, "status");
  const scopeType = requiredUnion(
    record["scopeType"],
    blacklistScopeTypes,
    "scopeType",
  );
  const reasonCode = requiredUnion(
    record["reasonCode"],
    blacklistReasonCodes,
    "reasonCode",
  );
  return Object.freeze({
    id: requiredText(record["id"], "id"),
    customerId: requiredText(record["customerId"], "customerId"),
    customerName: requiredText(record["customerName"], "customerName"),
    customerEmail: optionalText(record["customerEmail"]),
    caseName: requiredText(record["caseName"], "caseName"),
    scopeType,
    scopeId: requiredText(record["scopeId"], "scopeId"),
    reasonCode,
    reason: requiredText(record["reason"], "reason"),
    evidence: requiredText(record["evidence"], "evidence"),
    status,
    startsAt: optionalInstant(record["startsAt"]),
    endsAt: optionalInstant(record["endsAt"]),
    reviewerId: optionalText(record["reviewerId"]),
    reviewerEmail: optionalText(record["reviewerEmail"]),
    createdBy: optionalText(record["createdBy"]),
    createdByEmail: optionalText(record["createdByEmail"]),
    createdAt: optionalInstant(record["createdAt"]),
    version: typeof record["version"] === "number" ? record["version"] : 0,
    restrictsOrdering: record["restrictsOrdering"] === true,
  });
}

export function adaptBlacklistCases(value: unknown): readonly BlacklistCase[] {
  const cases = Array.isArray(value)
    ? value
    : typeof value === "object" &&
        value !== null &&
        Array.isArray((value as Record<string, unknown>)["content"])
      ? ((value as Record<string, unknown>)["content"] as unknown[])
      : null;
  if (cases === null) {
    throw new TypeError("Invalid blacklist case list");
  }
  return Object.freeze(cases.map(adaptBlacklistCase));
}

export { backendScopeTypeByKind };

function requiredText(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim().length === 0) {
    throw new TypeError(`Missing blacklist ${field}`);
  }
  return value;
}

function optionalText(value: unknown): string | null {
  return typeof value === "string" && value.length > 0 ? value : null;
}

function optionalInstant(value: unknown): UtcInstant | null {
  if (value === null || value === undefined) return null;
  return parseUtcInstant(value);
}

function requiredUnion<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T)) {
    throw new TypeError(`Invalid blacklist ${field}`);
  }
  return value as T;
}
