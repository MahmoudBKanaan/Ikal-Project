import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";

export const auditEventPermissions = Object.freeze({
  read: "audit.read",
  export: null,
});

export const auditEventOperations = Object.freeze({
  list: "GET /api/v1/audit/events",
  search: "POST /api/v1/audit/events/search",
  detail: "GET /api/v1/audit/events/{id}",
  export: null,
});

export interface AuditEventViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly actorUserId: string;
  readonly action: string;
  readonly resourceType: string;
  readonly resourceId: string;
  readonly requestId: string | null;
  readonly hasDetails: boolean;
  readonly createdAt: UtcInstant;
}

export type SafeJsonValue =
  | null
  | boolean
  | number
  | string
  | readonly SafeJsonValue[]
  | { readonly [key: string]: SafeJsonValue };

export interface AuditEventDetailViewModel extends AuditEventViewModel {
  readonly details: SafeJsonValue | null;
}

export function adaptAuditEvent(value: unknown): AuditEventViewModel {
  if (!isRecord(value)) throw new Error("Invalid audit event response");
  return Object.freeze({
    id: requiredUuid(value["id"], "id"),
    companyId: requiredUuid(value["ikalCompanyId"], "ikalCompanyId"),
    legalEntityId: optionalUuid(value["legalEntityId"], "legalEntityId"),
    brandId: optionalUuid(value["brandId"], "brandId"),
    actorUserId: requiredUuid(value["actorUserId"], "actorUserId"),
    action: requiredText(value["action"], "action"),
    resourceType: requiredText(value["resourceType"], "resourceType"),
    resourceId: requiredUuid(value["resourceId"], "resourceId"),
    requestId: optionalUuid(value["requestId"], "requestId"),
    hasDetails:
      typeof value["detailsJson"] === "string" &&
      value["detailsJson"].trim() !== "",
    createdAt: parseUtcInstant(value["createdAt"]),
  });
}

export function adaptAuditEventList(
  value: unknown,
): readonly AuditEventViewModel[] {
  if (!Array.isArray(value)) throw new Error("Invalid audit event list");
  return Object.freeze(value.map(adaptAuditEvent));
}

export function adaptAuditEventDetail(
  value: unknown,
): AuditEventDetailViewModel {
  const summary = adaptAuditEvent(value);
  if (!isRecord(value)) throw new Error("Invalid audit event detail");
  return Object.freeze({
    ...summary,
    details: parseSafeAuditDetails(value["detailsJson"]),
  });
}

export function parseSafeAuditDetails(value: unknown): SafeJsonValue | null {
  if (value == null || value === "") return null;
  if (typeof value !== "string" || value.length > 65_536)
    throw new Error("Invalid audit details");
  let parsed: unknown;
  try {
    parsed = JSON.parse(value) as unknown;
  } catch {
    throw new Error("Invalid audit details");
  }
  const budget = { nodes: 0 };
  return normalizeSafeJson(parsed, 0, budget);
}

export function auditEventAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(auditEventPermissions.read),
    mayExport: false,
  });
}

export interface AuditEventFilters {
  readonly actorUserId: string | null;
  readonly action: string | null;
  readonly resourceType: string | null;
  readonly resourceId: string | null;
  readonly requestId: string | null;
  readonly createdFrom: UtcInstant | null;
  readonly createdTo: UtcInstant | null;
  readonly limit: number;
  readonly offset: number;
}

export interface AuditViewerSearchInput {
  readonly action: string;
  readonly resourceType: string;
  readonly requestId: string;
  readonly createdFrom: string;
  readonly createdTo: string;
}

export function auditEventsQueryKey(
  scope: CurrentScope,
  filters: AuditEventFilters,
) {
  return [
    "audit",
    "events",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    filters.actorUserId,
    filters.action,
    filters.resourceType,
    filters.resourceId,
    filters.requestId,
    filters.createdFrom,
    filters.createdTo,
    filters.limit,
    filters.offset,
  ] as const;
}

export const auditEventsScopePolicy = Object.freeze({
  backendScopes: ["company", "legal-entity", "brand"],
  unsupportedBackendScopes: ["outlet", "kitchen"],
  cacheIncludesAllFiveScopes: true,
  backendAuthorizationFinal: true,
  cancelInFlightOnChange: true,
  clearQueriesOnChange: true,
  closeDetailOnChange: true,
  persistentCache: false,
});

export const auditEventsDisplayPolicy = Object.freeze({
  desktop: "table",
  tablet: "compact-scrollable-table",
  mobile: "cards",
  equivalentFieldsAndActions: true,
  hoverOnlyBehavior: false,
  identifiers: "bdi",
  timeZone: "Asia/Riyadh",
  currency: "not-applicable-no-money-field",
  clientFinancialCalculations: false,
});

export const auditEventsPrivacyPolicy = Object.freeze({
  ipAddressInList: false,
  userAgentInList: false,
  rawDetailsJsonInList: false,
  sensitiveFilterValuesInUrl: false,
  persistentStorage: false,
  persistentQueryCache: false,
  logs: false,
  analytics: false,
  screenshotsContainRealAuditData: false,
  fixturesContainRealAuditData: false,
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
  ],
});

export const auditViewerContract = Object.freeze({
  appendOnly: true,
  readOnly: true,
  updateControls: false,
  deleteControls: false,
  timestamp: "implemented",
  actor: "implemented",
  action: "implemented",
  resource: "implemented",
  scope: "company-legal-entity-brand",
  requestId: "implemented",
  riskMarker: "absent-from-audit-contract",
  search: "implemented-by-backend-search",
  filters: "implemented-by-backend-search",
  detailSheet: "implemented-structural",
});

export const auditDetailsViewerPolicy = Object.freeze({
  parseJsonOnly: true,
  maximumSourceCharacters: 65_536,
  maximumDepth: 8,
  maximumNodes: 1_000,
  renderAsText: true,
  dangerouslySetInnerHTML: false,
  executeMarkup: false,
  executeLinks: false,
});

export const auditExportPolicy = Object.freeze({
  enabled: false,
  endpoint: null,
  permission: null,
  bounds: null,
  confirmation: "required-if-contract-added",
  auditReference: "required-if-contract-added",
});

export const auditSupportReferencePolicy = Object.freeze({
  requestIdVisible: true,
  correlationIdField: "not-present-in-audit-event-response",
  supportToolUrlTemplate: null,
  automaticExternalLink: false,
  secretsInReference: false,
  copyOrCallbackOnlyUntilApproved: true,
});

export type AuditEventsState =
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
        | "submitting";
    }
  | {
      readonly kind: "success";
      readonly events: readonly AuditEventViewModel[];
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

function normalizeSafeJson(
  value: unknown,
  depth: number,
  budget: { nodes: number },
): SafeJsonValue {
  budget.nodes += 1;
  if (budget.nodes > 1_000 || depth > 8)
    throw new Error("Audit details exceed safe limits");
  if (value === null || typeof value === "boolean" || typeof value === "string")
    return value;
  if (typeof value === "number" && Number.isFinite(value)) return value;
  if (Array.isArray(value))
    return Object.freeze(
      value.map((item) => normalizeSafeJson(item, depth + 1, budget)),
    );
  if (isRecord(value)) {
    const normalized: Record<string, SafeJsonValue> = Object.create(
      null,
    ) as Record<string, SafeJsonValue>;
    for (const [key, item] of Object.entries(value)) {
      normalized[key] = normalizeSafeJson(item, depth + 1, budget);
    }
    return Object.freeze(normalized);
  }
  throw new Error("Invalid audit details");
}
