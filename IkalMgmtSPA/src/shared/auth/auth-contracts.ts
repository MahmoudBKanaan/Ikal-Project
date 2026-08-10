import { ApiContractError } from "@shared/api/contracts/api-response";

export type UserType =
  "INTERNAL" | "CUSTOMER" | "EMPLOYEE" | "APPLICANT" | "SYSTEM";
export type UserStatus = "ACTIVE" | "DISABLED";

export interface LoginResponse {
  readonly userId: string;
  readonly ikalCompanyId: string;
  readonly userType: UserType;
  readonly mfaRequired: boolean;
  readonly passwordResetRequired: boolean;
}

export interface SessionScope {
  readonly type:
    | "IKAL_COMPANY"
    | "LEGAL_ENTITY"
    | "BRAND"
    | "OUTLET"
    | "KITCHEN"
    | "DEPARTMENT"
    | "SALES_CHANNEL"
    | "SELF";
  readonly resourceId: string;
}

export interface CurrentUserSession {
  readonly userId: string;
  readonly ikalCompanyId: string;
  readonly userType: "INTERNAL";
  readonly status: UserStatus;
  readonly mfaEnabled: boolean;
  readonly effectivePermissions: readonly string[];
  readonly resolvedScopes: readonly SessionScope[];
}

const record = (value: unknown, name: string): Record<string, unknown> => {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new ApiContractError(`${name} must be an object`);
  }
  return value as Record<string, unknown>;
};
const string = (value: unknown, name: string): string => {
  if (typeof value !== "string" || value.length === 0) {
    throw new ApiContractError(`${name} must be a non-empty string`);
  }
  return value;
};
const boolean = (value: unknown, name: string): boolean => {
  if (typeof value !== "boolean")
    throw new ApiContractError(`${name} must be boolean`);
  return value;
};

export function parseLoginResponse(value: unknown): LoginResponse {
  const data = record(value, "login");
  const userType = string(data["userType"], "login.userType") as UserType;
  if (
    !["INTERNAL", "CUSTOMER", "EMPLOYEE", "APPLICANT", "SYSTEM"].includes(
      userType,
    )
  ) {
    throw new ApiContractError("login.userType is invalid");
  }
  return Object.freeze({
    userId: string(data["userId"], "login.userId"),
    ikalCompanyId: string(data["ikalCompanyId"], "login.ikalCompanyId"),
    userType,
    mfaRequired: boolean(data["mfaRequired"], "login.mfaRequired"),
    passwordResetRequired: boolean(
      data["passwordResetRequired"],
      "login.passwordResetRequired",
    ),
  });
}

export function requireInternalLogin(login: LoginResponse): LoginResponse {
  if (login.userType !== "INTERNAL") {
    throw new ApiContractError("IFM requires an INTERNAL identity");
  }
  return login;
}

export function parseCurrentUserSession(value: unknown): CurrentUserSession {
  const data = record(value, "session");
  if (data["userType"] !== "INTERNAL") {
    throw new ApiContractError("IFM requires an INTERNAL session");
  }
  const permissions = data["effectivePermissions"];
  const scopes = data["resolvedScopes"];
  if (
    !Array.isArray(permissions) ||
    permissions.some((item) => typeof item !== "string")
  ) {
    throw new ApiContractError("session.effectivePermissions must be strings");
  }
  if (!Array.isArray(scopes))
    throw new ApiContractError("session.resolvedScopes must be an array");
  return Object.freeze({
    userId: string(data["userId"], "session.userId"),
    ikalCompanyId: string(data["ikalCompanyId"], "session.ikalCompanyId"),
    userType: "INTERNAL",
    status:
      data["status"] === "ACTIVE"
        ? "ACTIVE"
        : data["status"] === "DISABLED"
          ? "DISABLED"
          : (() => {
              throw new ApiContractError("session.status is invalid");
            })(),
    mfaEnabled: boolean(data["mfaEnabled"], "session.mfaEnabled"),
    effectivePermissions: Object.freeze(permissions as string[]),
    resolvedScopes: Object.freeze(
      scopes.map((item) => {
        const scope = record(item, "session.scope");
        const type = string(scope["type"], "session.scope.type");
        if (
          ![
            "IKAL_COMPANY",
            "LEGAL_ENTITY",
            "BRAND",
            "OUTLET",
            "KITCHEN",
            "DEPARTMENT",
            "SALES_CHANNEL",
            "SELF",
          ].includes(type)
        ) {
          throw new ApiContractError("session.scope.type is invalid");
        }
        return Object.freeze({
          type: type as SessionScope["type"],
          resourceId: string(scope["resourceId"], "session.scope.resourceId"),
        });
      }),
    ),
  });
}
