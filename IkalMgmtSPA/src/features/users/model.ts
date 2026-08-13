import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export const usersPermissions = Object.freeze({
  read: "security.user.read",
  manage: "security.user.manage",
  scopeManage: "security.scope.manage",
});

export function usersAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(usersPermissions.read),
    mayManage: permissions.has(usersPermissions.manage),
    mayManageScopes: permissions.has(usersPermissions.scopeManage),
  });
}

const userTypes = [
  "INTERNAL",
  "CUSTOMER",
  "EMPLOYEE",
  "APPLICANT",
  "SYSTEM",
] as const;
const userStatuses = ["ACTIVE", "DISABLED"] as const;

export interface UserDirectoryRow {
  readonly id: string;
  readonly companyId: string;
  readonly displayName: string;
  readonly maskedEmail: string | null;
  readonly maskedPhone: string | null;
  readonly userType: (typeof userTypes)[number];
  readonly status: (typeof userStatuses)[number];
  readonly mfaEnabled: boolean | null;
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
  return Object.freeze({
    id: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    displayName: text(value["displayName"], "displayName"),
    maskedEmail:
      value["email"] == null ? null : maskEmail(text(value["email"], "email")),
    maskedPhone:
      value["phone"] == null ? null : maskPhone(text(value["phone"], "phone")),
    userType: enumValue(value["userType"], userTypes, "userType"),
    status: enumValue(value["status"], userStatuses, "status"),
    mfaEnabled:
      value["mfaEnabled"] == null
        ? null
        : booleanValue(value["mfaEnabled"], "mfaEnabled"),
  });
}

export function adaptInternalUserProvisioningResult(
  value: unknown,
): InternalUserProvisioningResult {
  if (!record(value)) throw new Error("Invalid internal user result");
  return Object.freeze({
    userId: uuid(value["userId"], "userId"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    maskedEmail: maskEmail(text(value["email"], "email")),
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
  maskedContact: "frontend-derived-from-authorized-response",
  userType: true,
  status: true,
  mfa: true,
  roles: false,
  scopes: false,
  lastLogin: false,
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

function maskEmail(value: string): string {
  const at = value.lastIndexOf("@");
  if (at < 1) return "***";
  return `${value[0] ?? "*"}***${value.slice(at)}`;
}

function maskPhone(value: string): string {
  const digits = value.replace(/\D/gu, "");
  return digits.length < 4 ? "***" : `***${digits.slice(-4)}`;
}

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
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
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
