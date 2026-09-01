import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import { isCanonicalPostgresUuid } from "@shared/api/adapters/postgres-uuid";
import { Permission } from "@shared/permissions/permission-catalogue";

export const auditEventPermissions = Object.freeze({
  read: Permission.AuditRead,
  export: Permission.AuditExport,
});

export const auditEventOperations = Object.freeze({
  search: generatedOperationDescriptor("searchAuditEvents"),
  detail: generatedOperationDescriptor("getAuditEvent"),
  export: generatedOperationDescriptor("exportAuditEvents"),
});

export interface AuditEventViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string | null;
  readonly brandId: string | null;
  readonly actorUserId: string | null;
  readonly action: string;
  readonly resourceType: string | null;
  readonly resourceId: string | null;
  readonly requestId: string | null;
  readonly correlationId: string | null;
  readonly actorDisplayNameEn: string | null;
  readonly actorDisplayNameAr: string | null;
  readonly companyDisplayNameEn: string | null;
  readonly companyDisplayNameAr: string | null;
  readonly legalEntityDisplayNameEn: string | null;
  readonly legalEntityDisplayNameAr: string | null;
  readonly brandDisplayNameEn: string | null;
  readonly brandDisplayNameAr: string | null;
  readonly resourceDisplayNameEn: string | null;
  readonly resourceDisplayNameAr: string | null;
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
    actorUserId: optionalUuid(value["actorUserId"], "actorUserId"),
    action: requiredText(value["action"], "action"),
    resourceType: optionalText(value["resourceType"], "resourceType"),
    resourceId: optionalUuid(value["resourceId"], "resourceId"),
    requestId: optionalUuid(value["requestId"], "requestId"),
    correlationId: optionalText(value["correlationId"], "correlationId"),
    actorDisplayNameEn: optionalText(
      value["actorDisplayNameEn"],
      "actorDisplayNameEn",
    ),
    actorDisplayNameAr: optionalText(
      value["actorDisplayNameAr"],
      "actorDisplayNameAr",
    ),
    companyDisplayNameEn: optionalText(
      value["companyDisplayNameEn"],
      "companyDisplayNameEn",
    ),
    companyDisplayNameAr: optionalText(
      value["companyDisplayNameAr"],
      "companyDisplayNameAr",
    ),
    legalEntityDisplayNameEn: optionalText(
      value["legalEntityDisplayNameEn"],
      "legalEntityDisplayNameEn",
    ),
    legalEntityDisplayNameAr: optionalText(
      value["legalEntityDisplayNameAr"],
      "legalEntityDisplayNameAr",
    ),
    brandDisplayNameEn: optionalText(
      value["brandDisplayNameEn"],
      "brandDisplayNameEn",
    ),
    brandDisplayNameAr: optionalText(
      value["brandDisplayNameAr"],
      "brandDisplayNameAr",
    ),
    resourceDisplayNameEn: optionalText(
      value["resourceDisplayNameEn"],
      "resourceDisplayNameEn",
    ),
    resourceDisplayNameAr: optionalText(
      value["resourceDisplayNameAr"],
      "resourceDisplayNameAr",
    ),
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
    mayExport: permissions.has(auditEventPermissions.export),
  });
}

export interface AuditEventFilters {
  readonly actorUserId: string | null;
  readonly action: string | null;
  readonly resourceType: string | null;
  readonly resourceId: string | null;
  readonly requestId: string | null;
  readonly correlationId: string | null;
  readonly createdFrom: UtcInstant | null;
  readonly createdTo: UtcInstant | null;
  readonly limit: number;
  readonly offset: number;
}

export interface AuditViewerSearchInput {
  readonly actorUserId: string;
  readonly action: string;
  readonly resourceType: string;
  readonly resourceId: string;
  readonly requestId: string;
  readonly correlationId: string;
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
    filters.correlationId,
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
  desktop: "elevated-event-list",
  tablet: "responsive-event-list",
  mobile: "stacked-event-list",
  equivalentFieldsAndActions: true,
  hoverOnlyBehavior: false,
  identifiers: "resolved-to-display-labels",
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
  correlationId: "implemented",
  riskMarker: "absent-from-audit-contract",
  search: "implemented-by-backend-search",
  filters: "implemented-by-backend-search",
  detailDialog: "centered-material-dialog",
});

export const auditDetailsViewerPolicy = Object.freeze({
  parseJsonOnly: true,
  maskSensitiveKeys: true,
  maximumSourceCharacters: 65_536,
  maximumDepth: 8,
  maximumNodes: 1_000,
  renderAsText: true,
  dangerouslySetInnerHTML: false,
  executeMarkup: false,
  executeLinks: false,
});

export const auditExportPolicy = Object.freeze({
  enabled: true,
  endpoint: generatedOperationDescriptor("exportAuditEvents").split(" ", 2)[1],
  statusEndpoint: generatedOperationDescriptor("getReportExport").split(
    " ",
    2,
  )[1],
  permission: Permission.AuditExport,
  bounds: "server-enforced",
  confirmation: "not-required",
  auditReference: "audit.bulk_export",
});

export const auditSupportReferencePolicy = Object.freeze({
  requestIdVisible: false,
  correlationIdField: "support-status-only",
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
  if (!isCanonicalPostgresUuid(text)) throw new Error(`Invalid ${field}`);
  return text;
}

function optionalUuid(value: unknown, field: string): string | null {
  return value == null ? null : requiredUuid(value, field);
}

function optionalText(value: unknown, field: string): string | null {
  if (value == null) return null;
  return requiredText(value, field);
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
      normalized[key] = isSensitiveAuditKey(key)
        ? "[REDACTED]"
        : normalizeSafeJson(item, depth + 1, budget);
    }
    return Object.freeze(normalized);
  }
  throw new Error("Invalid audit details");
}

function isSensitiveAuditKey(key: string) {
  const normalized = key.toLowerCase().replace(/[^a-z0-9]/gu, "");
  return [
    "password",
    "passcode",
    "token",
    "authorization",
    "cookie",
    "session",
    "secret",
    "apikey",
    "otp",
    "pin",
    "cardnumber",
    "cvv",
    "cvc",
    "iban",
    "salary",
    "bankaccount",
    "filecontent",
    "documentcontent",
    "nationalid",
    "iqama",
    "email",
    "phone",
    "mobile",
    "fullname",
    "dateofbirth",
  ].some((part) => normalized.includes(part));
}
