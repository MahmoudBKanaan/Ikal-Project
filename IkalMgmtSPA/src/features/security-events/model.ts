import type { UtcInstant } from "@shared/api/adapters/date-time";
import { parseUtcInstant } from "@shared/api/adapters/date-time";
import { collectionContent } from "@shared/api/adapters/collection";
import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import { isCanonicalPostgresUuid } from "@shared/api/adapters/postgres-uuid";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const securityEventPermissions = Object.freeze({
  read: Permission.AuditSecurityRead,
  resolve: Permission.AuditSecurityEventResolve,
});

export const securityEventOperations = Object.freeze({
  list: generatedOperationDescriptor("listSecurityEvents"),
  detail: generatedOperationDescriptor("getSecurityEvent"),
  resolve: generatedOperationDescriptor("resolveSecurityEvent"),
});

export interface SecurityEventViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly actorUserId: string | null;
  readonly actorDisplayName: string | null;
  readonly actorEmail: string | null;
  readonly eventType: string;
  readonly riskLevel: string;
  readonly requestId: string | null;
  readonly createdAt: UtcInstant;
  readonly resolvedAt: UtcInstant | null;
  readonly resolvedBy: string | null;
  readonly resolverDisplayName: string | null;
  readonly resolverEmail: string | null;
  readonly resolutionReason: string | null;
}

export function adaptSecurityEvent(value: unknown): SecurityEventViewModel {
  if (!isRecord(value)) throw new Error("Invalid security event response");
  return Object.freeze({
    id: requiredUuid(value["id"], "id"),
    companyId: requiredUuid(value["ikalCompanyId"], "ikalCompanyId"),
    actorUserId: optionalUuid(value["actorUserId"], "actorUserId"),
    actorDisplayName: optionalText(value["actorDisplayName"]),
    actorEmail: optionalText(value["actorEmail"]),
    eventType: requiredText(value["eventType"], "eventType"),
    riskLevel: requiredText(value["riskLevel"], "riskLevel"),
    requestId: optionalUuid(value["requestId"], "requestId"),
    createdAt: parseUtcInstant(value["createdAt"]),
    resolvedAt:
      value["resolvedAt"] == null ? null : parseUtcInstant(value["resolvedAt"]),
    resolvedBy: optionalUuid(value["resolvedBy"], "resolvedBy"),
    resolverDisplayName: optionalText(value["resolverDisplayName"]),
    resolverEmail: optionalText(value["resolverEmail"]),
    resolutionReason: optionalText(value["resolutionReason"]),
  });
}

export function adaptSecurityEventList(
  value: unknown,
): readonly SecurityEventViewModel[] {
  const content = collectionContent(value);
  if (!Array.isArray(content)) throw new Error("Invalid security event list");
  return Object.freeze(content.map(adaptSecurityEvent));
}

export function securityEventAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(securityEventPermissions.read),
    mayResolve: permissions.has(securityEventPermissions.resolve),
  });
}

export interface SecurityEventFilters {
  readonly actorUserId: string | null;
  readonly eventType: string | null;
  readonly riskLevel: string | null;
  readonly status: "OPEN" | "RESOLVED" | null;
  readonly requestId: string | null;
  readonly unresolvedOnly: boolean;
  readonly createdFrom: UtcInstant | null;
  readonly createdTo: UtcInstant | null;
  readonly limit: number;
  readonly offset: number;
}

export function securityEventsQueryKey(
  scope: CurrentScope,
  filters: SecurityEventFilters,
) {
  return [
    "audit",
    "security-events",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    filters.actorUserId,
    filters.eventType,
    filters.riskLevel,
    filters.status,
    filters.requestId,
    filters.unresolvedOnly,
    filters.createdFrom,
    filters.createdTo,
    filters.limit,
    filters.offset,
  ] as const;
}

export const securityEventsScopePolicy = Object.freeze({
  backendScopes: ["company"],
  unsupportedBackendScopes: ["legal-entity", "brand", "outlet", "kitchen"],
  cacheIncludesAllFiveScopes: true,
  backendAuthorizationFinal: true,
  cancelInFlightOnChange: true,
  clearQueriesOnChange: true,
  closeDetailOnChange: true,
  persistentCache: false,
});

export const securityEventsPrivacyPolicy = Object.freeze({
  ipAddressInList: false,
  userAgentInList: false,
  rawDetailsJsonInList: false,
  sensitiveFilterValuesInUrl: false,
  persistentStorage: false,
  persistentQueryCache: false,
  logs: false,
  analytics: false,
  screenshotsContainRealSecurityData: false,
  fixturesContainRealSecurityData: false,
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
  ],
});

export const securityEventsDisplayPolicy = Object.freeze({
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

export const securityEventDetailPolicy = Object.freeze({
  separateFromAuditEvents: true,
  route: "/audit/security-events",
  riskSource: "backend-riskLevel",
  clientCalculatedRisk: false,
  suspiciousIndicatorSource: "backend-eventType-only",
  clientEventClassification: false,
  actorIpSummary: "actor-visible-ip-restricted",
  userAgentVisible: false,
  detailsVisible: false,
});

export const securityEventResolutionPolicy = Object.freeze({
  confirmationRequired: true,
  endpointAcceptsBody: true,
  resolverNote: "required-3-to-500-characters",
  serverAuthoritative: true,
  immutableResolutionEvidence: ["resolvedAt", "resolvedBy"],
  optimisticResolution: false,
});

export const securityEventDashboardPolicy = Object.freeze({
  severitySource: "backend-riskLevel",
  clientCalculatedRisk: false,
  dashboardLink: null,
  dashboardAggregateContract: "absent",
});

export type SecurityEventsState =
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
      readonly events: readonly SecurityEventViewModel[];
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

function optionalText(value: unknown): string | null {
  return value == null ? null : requiredText(value, "optional text");
}
