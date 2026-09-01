import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { highRiskActions } from "@shared/permissions/high-risk-actions";
import {
  isPermissionCode,
  Permission,
} from "@shared/permissions/permission-catalogue";

export const rolesPermissions = Object.freeze({
  read: Permission.SecurityRoleRead,
  manage: Permission.SecurityRoleManage,
  permissionRead: Permission.SecurityPermissionRead,
});

export function rolesAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(rolesPermissions.read),
    mayManage: permissions.has(rolesPermissions.manage),
    mayReadPermissionCatalogue: permissions.has(
      rolesPermissions.permissionRead,
    ),
  });
}

const roleStatuses = ["ACTIVE", "INACTIVE"] as const;

export interface RoleListItem {
  readonly id: string;
  readonly companyId: string;
  readonly code: string;
  readonly name: Readonly<{ en: string; ar: string | null }>;
  readonly status: (typeof roleStatuses)[number];
}

export interface PermissionCatalogueItem {
  readonly id: string;
  readonly code: string;
  readonly domain: string;
  readonly resource: string;
  readonly action: string;
  readonly description: Readonly<{ en: string; ar: string | null }>;
}
export interface RoleDetail extends RoleListItem {
  readonly permissions: readonly PermissionCatalogueItem[];
}
export function adaptRoleDetail(value: unknown): RoleDetail {
  const role = adaptRoleListItem(value);
  if (!record(value) || !Array.isArray(value["permissions"]))
    throw new Error("Invalid role detail");
  return Object.freeze({
    ...role,
    permissions: Object.freeze(
      value["permissions"].map(adaptPermissionCatalogueItem),
    ),
  });
}

export function adaptRoleListItem(value: unknown): RoleListItem {
  if (!record(value)) throw new Error("Invalid role");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    code: text(value["code"], "code"),
    name: Object.freeze({
      en: text(value["nameEn"], "nameEn"),
      ar: optionalText(value["nameAr"], "nameAr"),
    }),
    status: enumValue(value["status"], roleStatuses, "status"),
  });
}

export function adaptPermissionCatalogueItem(
  value: unknown,
): PermissionCatalogueItem {
  if (!record(value)) throw new Error("Invalid permission");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    code: text(value["code"], "code"),
    domain: text(value["domain"], "domain"),
    resource: text(value["resource"], "resource"),
    action: text(value["action"], "action"),
    description: Object.freeze({
      en: text(value["descriptionEn"], "descriptionEn"),
      ar: optionalText(value["descriptionAr"], "descriptionAr"),
    }),
  });
}

export interface PermissionGroup {
  readonly domain: string;
  readonly resources: readonly {
    readonly resource: string;
    readonly permissions: readonly PermissionCatalogueItem[];
  }[];
}

export function groupPermissions(
  permissions: readonly PermissionCatalogueItem[],
): readonly PermissionGroup[] {
  const domains = new Map<string, Map<string, PermissionCatalogueItem[]>>();
  for (const permission of permissions) {
    const resources =
      domains.get(permission.domain) ??
      new Map<string, PermissionCatalogueItem[]>();
    const items = resources.get(permission.resource) ?? [];
    items.push(permission);
    resources.set(permission.resource, items);
    domains.set(permission.domain, resources);
  }
  return [...domains.entries()]
    .sort(([left], [right]) => left.localeCompare(right))
    .map(([domain, resources]) =>
      Object.freeze({
        domain,
        resources: Object.freeze(
          [...resources.entries()]
            .sort(([left], [right]) => left.localeCompare(right))
            .map(([resource, items]) =>
              Object.freeze({
                resource,
                permissions: Object.freeze(
                  [...items].sort((left, right) =>
                    left.action.localeCompare(right.action),
                  ),
                ),
              }),
            ),
        ),
      }),
    );
}

const approvedHighRiskCodes = new Set(Object.values(highRiskActions));

export function isApprovedHighRiskPermission(code: string): boolean {
  return (
    isPermissionCode(code) &&
    approvedHighRiskCodes.has(
      code as (typeof highRiskActions)[keyof typeof highRiskActions],
    )
  );
}

export type PermissionChangeAction = "assign" | "remove";

export function permissionChangeWarning(
  permission: PermissionCatalogueItem,
  action: PermissionChangeAction,
  locale: "ar" | "en",
): Readonly<{
  highRisk: boolean;
  title: string;
  consequence: string;
}> {
  const highRisk = isApprovedHighRiskPermission(permission.code);
  const ar = locale === "ar";
  const assigning = action === "assign";
  return Object.freeze({
    highRisk,
    title: highRisk
      ? ar
        ? "تحذير صلاحية عالية المخاطر"
        : "High-privilege permission warning"
      : ar
        ? assigning
          ? "تعيين صلاحية"
          : "إزالة صلاحية"
        : assigning
          ? "Assign permission"
          : "Remove permission",
    consequence: highRisk
      ? ar
        ? `الصلاحية ${permission.code} عالية المخاطر. سيُحدَّث الوصول الفعلي والجلسة والتنقل فوراً بعد التأكيد.`
        : `Permission ${permission.code} is high-privilege. Effective access, the current session, and navigation refresh immediately after confirmation.`
      : ar
        ? `سيتم ${assigning ? "تعيين" : "إزالة"} ${permission.code}. يتحدث الوصول الفعلي بعد حفظ الخادم.`
        : `${assigning ? "Assign" : "Remove"} ${permission.code}. Effective access refreshes after the backend commits the change.`,
  });
}

export const roleAccessRefreshPolicy = Object.freeze({
  invalidate: Object.freeze(["roles", "permissions", "users"] as const),
  refreshCurrentSession: true,
  rebuildNavigationFromSession: true,
  affectedUsersImpact: "unknown-until-backend-projection",
});

export function rolesQueryKey(scope: CurrentScope) {
  return [
    "security",
    "roles",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export function permissionsQueryKey(scope: CurrentScope) {
  return [
    "security",
    "permissions",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export const rolesPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  payloadsAllowedInUrlsLogsOrAnalytics: false,
  screenshotsMayContainRealAccessData: false,
  realAssignmentsInFixtures: false,
  clearOnLogoutOrScopeChange: true,
});

export const rolesDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  instantSource: "backend-only",
  currency: "not-applicable-no-money-field",
});

export type RolesState =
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
  | { readonly kind: "success"; readonly roles: readonly RoleListItem[] };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function optionalText(value: unknown, field: string): string | null {
  if (value == null) return null;
  return text(value, field);
}

function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  // PostgreSQL's UUID type accepts canonical UUID text independently of RFC
  // version and variant bits. Development fixtures intentionally use stable
  // version-0 company IDs and version-8 role IDs, so narrowing this API field
  // to UUID versions 1-5 makes an otherwise valid list response fail closed.
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu.test(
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
