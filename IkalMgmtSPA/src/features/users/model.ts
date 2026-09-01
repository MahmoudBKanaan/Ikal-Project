import { Permission } from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { isScopeType, type ScopeType } from "@shared/scope/scope-catalogue";
import { maskPii } from "@shared/privacy/pii";
import { isTechnicalRoleCode } from "./privilege-policy";

export const usersPermissions = Object.freeze({
  read: Permission.SecurityUserRead,
  manage: Permission.SecurityUserManage,
  scopeManage: Permission.SecurityScopeManage,
});

export function usersAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(usersPermissions.read),
    mayManage: permissions.has(usersPermissions.manage),
    mayManageScopes: permissions.has(usersPermissions.scopeManage),
  });
}

export const userDirectoryTypes = [
  "INTERNAL",
  "CUSTOMER",
  "EMPLOYEE",
  "APPLICANT",
  "SYSTEM",
] as const;
const userTypes = userDirectoryTypes;
export const userDirectoryStatuses = ["ACTIVE", "DISABLED"] as const;
const userStatuses = userDirectoryStatuses;

export interface UserAssignedScopeViewModel {
  readonly id: string;
  readonly type: ScopeType;
  readonly resourceId: string;
}

export interface UserDirectoryRow {
  readonly id: string;
  readonly companyId: string;
  readonly displayName: string;
  readonly maskedEmail: string | null;
  readonly maskedPhone: string | null;
  readonly userType: (typeof userTypes)[number];
  readonly status: (typeof userStatuses)[number];
  readonly mfaEnabled: boolean | null;
  readonly lastLoginAt: string | null;
  readonly accountLocked: boolean;
  readonly activeSessionCount: number;
  readonly roleCodes: readonly string[];
  readonly assignedScopes: readonly UserAssignedScopeViewModel[];
  readonly technicalRole: boolean;
}

export interface UserDirectoryFilters {
  readonly query: string;
  readonly userType: "ALL" | UserDirectoryRow["userType"];
  readonly status: "ALL" | UserDirectoryRow["status"];
  readonly roleCode: string;
  readonly mfa: "ALL" | "ENABLED" | "DISABLED" | "UNKNOWN";
  readonly account: "ALL" | "LOCKED" | "UNLOCKED";
  readonly sessions: "ALL" | "ACTIVE" | "NONE";
}

export const defaultUserDirectoryFilters: UserDirectoryFilters = Object.freeze({
  query: "",
  userType: "ALL",
  status: "ALL",
  roleCode: "",
  mfa: "ALL",
  account: "ALL",
  sessions: "ALL",
});

export function activeUserDirectoryFilterCount(
  filters: UserDirectoryFilters,
): number {
  return [
    filters.query.trim() !== "",
    filters.userType !== "ALL",
    filters.status !== "ALL",
    filters.roleCode !== "",
    filters.mfa !== "ALL",
    filters.account !== "ALL",
    filters.sessions !== "ALL",
  ].filter(Boolean).length;
}

export function filterUserDirectory(
  users: readonly UserDirectoryRow[],
  filters: UserDirectoryFilters,
  locale: "ar" | "en",
): readonly UserDirectoryRow[] {
  const query = filters.query.trim().toLocaleLowerCase(locale);
  return users.filter((user) => {
    if (query !== "") {
      const searchable = [
        user.displayName,
        user.maskedEmail ?? "",
        user.maskedPhone ?? "",
        user.id,
        ...user.roleCodes,
      ]
        .join(" ")
        .toLocaleLowerCase(locale);
      if (!searchable.includes(query)) return false;
    }
    if (filters.userType !== "ALL" && user.userType !== filters.userType)
      return false;
    if (filters.status !== "ALL" && user.status !== filters.status)
      return false;
    if (filters.roleCode !== "" && !user.roleCodes.includes(filters.roleCode))
      return false;
    if (
      filters.mfa !== "ALL" &&
      (filters.mfa === "ENABLED"
        ? user.mfaEnabled !== true
        : filters.mfa === "DISABLED"
          ? user.mfaEnabled !== false
          : user.mfaEnabled !== null)
    )
      return false;
    if (
      filters.account !== "ALL" &&
      (filters.account === "LOCKED" ? !user.accountLocked : user.accountLocked)
    )
      return false;
    if (
      filters.sessions !== "ALL" &&
      (filters.sessions === "ACTIVE"
        ? user.activeSessionCount === 0
        : user.activeSessionCount > 0)
    )
      return false;
    return true;
  });
}

export interface InternalUserProvisioningResult {
  readonly userId: string;
  readonly companyId: string;
  readonly maskedEmail: string;
  readonly userType: (typeof userTypes)[number];
  readonly passwordResetRequired: boolean;
  readonly companyScopeAssigned: boolean;
}

export function adaptUserDirectoryRow(value: unknown): UserDirectoryRow {
  if (!record(value)) throw new Error("Invalid user");
  if ("identities" in value && Array.isArray(value["identities"])) {
    for (const identity of value["identities"]) {
      if (record(identity) && "providerSubject" in identity) {
        throw new Error("Identity subjects are forbidden");
      }
    }
  }
  const roleCodes = optionalStringList(value["roleCodes"]);
  return Object.freeze({
    id: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    displayName: text(value["displayName"], "displayName"),
    maskedEmail: maskedContact(value, "maskedEmail", "email", "email"),
    maskedPhone: maskedContact(value, "maskedPhone", "phone", "phone"),
    userType: enumValue(value["userType"], userTypes, "userType"),
    status: enumValue(value["status"], userStatuses, "status"),
    mfaEnabled:
      value["mfaEnabled"] == null
        ? null
        : booleanValue(value["mfaEnabled"], "mfaEnabled"),
    lastLoginAt:
      value["lastLoginAt"] == null
        ? null
        : text(value["lastLoginAt"], "lastLoginAt"),
    accountLocked:
      value["accountLocked"] == null
        ? false
        : booleanValue(value["accountLocked"], "accountLocked"),
    activeSessionCount: optionalCount(value["activeSessionCount"]),
    roleCodes,
    assignedScopes: optionalAssignedScopes(value["assignedScopes"]),
    technicalRole: roleCodes.some(isTechnicalRoleCode),
  });
}

export function adaptInternalUserProvisioningResult(
  value: unknown,
): InternalUserProvisioningResult {
  if (!record(value)) throw new Error("Invalid internal user result");
  return Object.freeze({
    userId: uuid(value["userId"], "userId"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    maskedEmail: maskPii(text(value["email"], "email"), "email"),
    userType: enumValue(value["userType"], userTypes, "userType"),
    passwordResetRequired: booleanValue(
      value["passwordResetRequired"],
      "passwordResetRequired",
    ),
    companyScopeAssigned: booleanValue(
      value["companyScopeAssigned"],
      "companyScopeAssigned",
    ),
  });
}

export interface DisableUserResult {
  readonly userId: string;
  readonly status: "DISABLED";
  readonly revokedRefreshTokens: number;
}

export interface UserSessionRow {
  readonly id: string;
  readonly issuedAt: string;
  readonly expiresAt: string;
  readonly lastUsedAt: string | null;
  readonly active: boolean;
}

export function adaptUserSession(value: unknown): UserSessionRow {
  if (!record(value)) throw new Error("Invalid user session");
  if ("tokenHash" in value) throw new Error("Session secrets are forbidden");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    issuedAt: text(value["issuedAt"], "issuedAt"),
    expiresAt: text(value["expiresAt"], "expiresAt"),
    lastUsedAt:
      value["lastUsedAt"] == null
        ? null
        : text(value["lastUsedAt"], "lastUsedAt"),
    active: booleanValue(value["active"], "active"),
  });
}

export function adaptDisableUserResult(value: unknown): DisableUserResult {
  if (!record(value)) throw new Error("Invalid disable result");
  const status = enumValue(value["status"], userStatuses, "status");
  if (status !== "DISABLED") throw new Error("Invalid disable status");
  const revokedRefreshTokens = value["revokedRefreshTokens"];
  if (
    typeof revokedRefreshTokens !== "number" ||
    !Number.isInteger(revokedRefreshTokens) ||
    revokedRefreshTokens < 0
  )
    throw new Error("Invalid revokedRefreshTokens");
  return Object.freeze({
    userId: uuid(value["userId"], "userId"),
    status,
    revokedRefreshTokens,
  });
}

export function usersQueryKey(scope: CurrentScope) {
  return [
    "security",
    "users",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export const usersPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  rawContactsInViewModel: false,
  identityRecordsInViewModel: false,
  payloadsAllowedInUrlsLogsOrAnalytics: false,
  screenshotsOrFixturesMayContainRealData: false,
  clearOnLogoutOrScopeChange: true,
});

export const usersDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  instantSource: "backend-only",
  currency: "not-applicable-no-money-field",
});

export const usersDirectoryContract = Object.freeze({
  maskedContact: "server-masked-or-frontend-derived",
  userType: true,
  status: true,
  mfa: true,
  roles: true,
  scopes: true,
  lastLogin: true,
  accountLocked: true,
  activeSessionCount: true,
  clientFilters: true,
  serverSearch: false,
  serverFilters: false,
});

export type UsersState =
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
  | { readonly kind: "success"; readonly users: readonly UserDirectoryRow[] };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  // Backend IDs are Java/PostgreSQL UUIDs. Some seeded tenant and scope IDs are
  // deterministic (including version-zero forms), so validating an RFC
  // version/variant would reject otherwise valid API UUID values.
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu.test(
      result,
    )
  )
    throw new Error(`Invalid ${field}`);
  return result;
}

function booleanValue(value: unknown, field: string): boolean {
  if (typeof value !== "boolean") throw new Error(`Invalid ${field}`);
  return value;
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

function maskedContact(
  value: Record<string, unknown>,
  maskedField: string,
  rawField: string,
  kind: "email" | "phone",
): string | null {
  const masked = value[maskedField];
  if (typeof masked === "string" && masked.trim() !== "") return masked;
  if (value[rawField] == null) return null;
  return maskPii(text(value[rawField], rawField), kind);
}

function optionalCount(value: unknown): number {
  if (value == null) return 0;
  if (typeof value !== "number" || !Number.isInteger(value) || value < 0) {
    throw new Error("Invalid activeSessionCount");
  }
  return value;
}

function optionalStringList(value: unknown): readonly string[] {
  if (value == null) return Object.freeze([]);
  if (!Array.isArray(value) || value.some((item) => typeof item !== "string")) {
    throw new Error("Invalid roleCodes");
  }
  return Object.freeze(value as string[]);
}

function optionalAssignedScopes(
  value: unknown,
): readonly UserAssignedScopeViewModel[] {
  if (value == null) return Object.freeze([]);
  if (!Array.isArray(value)) throw new Error("Invalid assignedScopes");
  return Object.freeze(
    value.map((item) => {
      if (!record(item)) throw new Error("Invalid assigned scope");
      const type = item["type"];
      if (typeof type !== "string" || !isScopeType(type)) {
        throw new Error("Invalid assigned scope type");
      }
      return Object.freeze({
        id: uuid(item["id"], "assignedScope.id"),
        type,
        resourceId: uuid(item["resourceId"], "assignedScope.resourceId"),
      });
    }),
  );
}
