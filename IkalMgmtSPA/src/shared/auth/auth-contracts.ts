import { ApiContractError } from "@shared/api/contracts/api-response";
import {
  knownPermissionCodes,
  type PermissionCode,
} from "@shared/permissions/permission-catalogue";
import {
  parseScopeRecord,
  type ScopeType,
} from "@shared/scope/scope-catalogue";

export type UserStatus = "ACTIVE" | "DISABLED";

export interface SessionScope {
  readonly type: ScopeType;
  readonly resourceId: string;
  readonly nameEn?: string;
  readonly nameAr?: string;
}

export interface CurrentUserSession {
  readonly userId: string;
  readonly ikalCompanyId: string;
  readonly ikalCompanyNameEn?: string;
  readonly ikalCompanyNameAr?: string;
  readonly userType: "INTERNAL";
  readonly status: UserStatus;
  readonly mfaEnabled: boolean;
  readonly devControlsAvailable?: boolean;
  readonly effectivePermissions: readonly PermissionCode[];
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
const optionalName = (value: unknown, name: string): string | undefined => {
  if (value === undefined || value === null) return undefined;
  return string(value, name);
};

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
  const ikalCompanyNameEn = optionalName(
    data["ikalCompanyNameEn"],
    "session.ikalCompanyNameEn",
  );
  const ikalCompanyNameAr = optionalName(
    data["ikalCompanyNameAr"],
    "session.ikalCompanyNameAr",
  );
  return Object.freeze({
    userId: string(data["userId"], "session.userId"),
    ikalCompanyId: string(data["ikalCompanyId"], "session.ikalCompanyId"),
    ...(ikalCompanyNameEn === undefined ? {} : { ikalCompanyNameEn }),
    ...(ikalCompanyNameAr === undefined ? {} : { ikalCompanyNameAr }),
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
    devControlsAvailable:
      data["devControlsAvailable"] === undefined
        ? false
        : boolean(data["devControlsAvailable"], "session.devControlsAvailable"),
    effectivePermissions: knownPermissionCodes(permissions as string[]),
    resolvedScopes: Object.freeze(
      scopes.map((item) => {
        try {
          return parseScopeRecord(record(item, "session.scope"));
        } catch (error) {
          throw new ApiContractError(
            error instanceof Error ? error.message : "session.scope is invalid",
          );
        }
      }),
    ),
  });
}
