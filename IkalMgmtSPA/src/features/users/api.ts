import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import {
  adaptDisableUserResult,
  adaptInternalUserProvisioningResult,
  adaptUserDirectoryRow,
} from "./model";

export interface ProvisionInternalUserRequest {
  readonly email: string;
  readonly displayName: string;
  readonly phone: string | null;
  readonly userType: "INTERNAL" | "EMPLOYEE";
  readonly temporaryPassword: string;
}

export interface UpdateUserRequest {
  readonly displayName?: string;
  readonly phone?: string | null;
  readonly status?: "ACTIVE" | "DISABLED";
  readonly mfaEnabled?: boolean;
}

export class UsersClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  provisionInternal(request: ProvisionInternalUserRequest) {
    return this.write(
      "/api/v1/security/internal-users",
      "POST",
      request,
      "security.users.provision-internal",
      adaptInternalUserProvisioningResult,
    );
  }

  update(userId: string, request: UpdateUserRequest) {
    return this.write(
      `/api/v1/security/users/${encodeURIComponent(userId)}`,
      "PATCH",
      request,
      "security.users.update",
      adaptUserDirectoryRow,
    );
  }

  disable(userId: string, reason: string) {
    return this.write(
      `/api/v1/security/users/${encodeURIComponent(userId)}/disable`,
      "POST",
      { reason },
      "security.users.disable",
      adaptDisableUserResult,
    );
  }

  assignRole(userId: string, roleId: string) {
    return this.write(
      `/api/v1/security/users/${encodeURIComponent(userId)}/roles`,
      "POST",
      { roleId },
      "security.users.assign-role",
      adaptUserDirectoryRow,
    );
  }

  assignScope(userId: string, accessScopeId: string) {
    return this.write(
      `/api/v1/security/users/${encodeURIComponent(userId)}/scopes`,
      "POST",
      { accessScopeId },
      "security.users.assign-scope",
      adaptUserDirectoryRow,
    );
  }

  private write<T>(
    path: `/${string}`,
    method: "POST" | "PATCH",
    body: unknown,
    operationKey: string,
    parseData: (value: unknown) => T,
  ) {
    return this.transport.request({
      operationKey,
      path,
      locale: this.locale(),
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      parseData,
      retryMode: "none",
    });
  }
}

export async function loadUsers(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "security.users.list",
      path: "/api/v1/security/users",
      locale,
      parseData: (value) => {
        if (!Array.isArray(value)) throw new Error("Invalid user list");
        return Object.freeze(value.map(adaptUserDirectoryRow));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

const parseUser = adaptUserDirectoryRow;
const write = async <T>(
  locale: ApiLocale,
  path: `/${string}`,
  method: "POST" | "PATCH" | "DELETE",
  body: unknown,
  parseData: (value: unknown) => T,
) =>
  (
    await apiRequest({
      operationKey: `security.users.${method.toLowerCase()}`,
      path,
      locale,
      method,
      ...(body === undefined
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
          }),
      parseData,
      retryMode: "none",
    })
  ).data;

export const createInternalUser = (
  locale: ApiLocale,
  body: ProvisionInternalUserRequest,
) =>
  write(
    locale,
    "/api/v1/security/internal-users",
    "POST",
    body,
    adaptInternalUserProvisioningResult,
  );
export const updateUser = (
  locale: ApiLocale,
  id: string,
  body: UpdateUserRequest,
) =>
  write(
    locale,
    `/api/v1/security/users/${encodeURIComponent(id)}`,
    "PATCH",
    body,
    parseUser,
  );
export const disableUser = (locale: ApiLocale, id: string, reason: string) =>
  write(
    locale,
    `/api/v1/security/users/${encodeURIComponent(id)}/disable`,
    "POST",
    { reason },
    adaptDisableUserResult,
  );
export const assignUserRole = (
  locale: ApiLocale,
  userId: string,
  roleId: string,
) =>
  write(
    locale,
    `/api/v1/security/users/${encodeURIComponent(userId)}/roles`,
    "POST",
    { roleId },
    parseUser,
  );
export const removeUserRole = (
  locale: ApiLocale,
  userId: string,
  roleId: string,
) =>
  write(
    locale,
    `/api/v1/security/users/${encodeURIComponent(userId)}/roles/${encodeURIComponent(roleId)}`,
    "DELETE",
    undefined,
    parseUser,
  );
export const assignUserScope = (
  locale: ApiLocale,
  userId: string,
  accessScopeId: string,
) =>
  write(
    locale,
    `/api/v1/security/users/${encodeURIComponent(userId)}/scopes`,
    "POST",
    { accessScopeId },
    parseUser,
  );
export const removeUserScope = (
  locale: ApiLocale,
  userId: string,
  scopeId: string,
) =>
  write(
    locale,
    `/api/v1/security/users/${encodeURIComponent(userId)}/scopes/${encodeURIComponent(scopeId)}`,
    "DELETE",
    undefined,
    parseUser,
  );

export interface EffectiveAccess {
  readonly userId: string;
  readonly effectivePermissions: readonly string[];
  readonly resolvedScopes: readonly {
    readonly type: string;
    readonly resourceId: string;
  }[];
}
export async function loadEffectiveAccess(
  locale: ApiLocale,
  userId: string,
): Promise<EffectiveAccess> {
  return (
    await apiRequest({
      operationKey: "security.users.effective-access",
      path: `/api/v1/security/users/${encodeURIComponent(userId)}/effective-access`,
      locale,
      parseData: (value) => {
        if (typeof value !== "object" || value === null)
          throw new Error("Invalid effective access");
        const v = value as Record<string, unknown>;
        if (
          typeof v["userId"] !== "string" ||
          !Array.isArray(v["effectivePermissions"]) ||
          !Array.isArray(v["resolvedScopes"])
        )
          throw new Error("Invalid effective access");
        return {
          userId: v["userId"],
          effectivePermissions: v["effectivePermissions"].filter(
            (x): x is string => typeof x === "string",
          ),
          resolvedScopes: v["resolvedScopes"].map((x) => {
            if (typeof x !== "object" || x === null)
              throw new Error("Invalid scope");
            const s = x as Record<string, unknown>;
            if (
              typeof s["type"] !== "string" ||
              typeof s["resourceId"] !== "string"
            )
              throw new Error("Invalid scope");
            return { type: s["type"], resourceId: s["resourceId"] };
          }),
        };
      },
      retryMode: "safe-read",
    })
  ).data;
}
export const revokeUserSessions = (locale: ApiLocale, userId: string) =>
  write(
    locale,
    `/api/v1/security/users/${encodeURIComponent(userId)}/sessions/revoke-all`,
    "POST",
    undefined,
    (value) => {
      if (typeof value !== "object" || value === null)
        throw new Error("Invalid revocation");
      return value as { revokedRefreshTokens: number; revokedAt: string };
    },
  );
