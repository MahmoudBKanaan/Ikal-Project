import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const scopesPermissions = Object.freeze({
  read: "security.scope.read",
  manage: "security.scope.manage",
  userRead: "security.user.read",
});

export function scopesAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(scopesPermissions.read),
    mayManage: permissions.has(scopesPermissions.manage),
    mayReadUsers: permissions.has(scopesPermissions.userRead),
  });
}

const scopeTypes = [
  "IKAL_COMPANY",
  "LEGAL_ENTITY",
  "BRAND",
  "OUTLET",
  "KITCHEN",
  "SELF",
  "DEPARTMENT",
  "SALES_CHANNEL",
] as const;

export interface AccessScopeListItem {
  readonly accessScopeId: string;
  readonly companyId: string;
  readonly scopeType: (typeof scopeTypes)[number];
  readonly targetId: string;
  readonly name: Readonly<{ en: string; ar: string | null }>;
}

export function adaptAccessScopeListItem(value: unknown): AccessScopeListItem {
  if (!record(value)) throw new Error("Invalid access scope");
  return Object.freeze({
    accessScopeId: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    scopeType: enumValue(value["scopeType"], scopeTypes, "scopeType"),
    targetId: uuid(value["scopeId"], "scopeId"),
    name: Object.freeze({
      en: text(value["nameEn"], "nameEn"),
      ar: optionalText(value["nameAr"], "nameAr"),
    }),
  });
}

export function scopesQueryKey(scope: CurrentScope, query = "") {
  return [
    "security",
    "scopes",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    query.trim(),
  ] as const;
}

export const scopesContract = Object.freeze({
  catalogue: true,
  bilingualLabels: true,
  serverSearch: true,
  hierarchyRelationships: false,
  assignedUsers: false,
  roleSelector: false,
  removeAssignment: true,
  effectiveAccessPreview: true,
  auditedSaveProjection: false,
});

export const scopesPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  payloadsAllowedInUrlsLogsOrAnalytics: false,
  screenshotsMayContainRealAssignments: false,
  realAssignmentsInFixtures: false,
  clearOnLogoutOrScopeChange: true,
});

export const scopesDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  instantSource: "backend-only",
  currency: "not-applicable-no-money-field",
});

export type ScopesState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "disabled" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | {
      readonly kind: "success";
      readonly scopes: readonly AccessScopeListItem[];
    };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function optionalText(value: unknown, field: string): string | null {
  return value == null ? null : text(value, field);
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

function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}
