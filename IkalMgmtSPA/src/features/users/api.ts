import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import {
  generatedOperationPath,
  type GeneratedSchema,
} from "@shared/api/adapters/generated-operations";
import {
  knownPermissionCodes,
  type PermissionCode,
} from "@shared/permissions/permission-catalogue";
import {
  parseScopeRecord,
  type ScopeType,
} from "@shared/scope/scope-catalogue";
import {
  adaptDisableUserResult,
  adaptInternalUserProvisioningResult,
  adaptUserDirectoryRow,
  adaptUserSession,
} from "./model";

export type ProvisionInternalUserRequest =
  GeneratedSchema<"CreateInternalUserRequest"> & {
    readonly roleIds?: readonly string[];
    readonly accessScopeIds?: readonly string[];
  };
export type UpdateUserRequest = GeneratedSchema<"UpdateUserRequest">;

export class UsersClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  provisionInternal(request: ProvisionInternalUserRequest) {
    return this.write(
      generatedOperationPath("createInternalUser"),
      "POST",
      request,
      "security.users.provision-internal",
      adaptInternalUserProvisioningResult,
    );
  }

  update(userId: string, request: UpdateUserRequest) {
    return this.write(
      generatedOperationPath("updateUser", { path: { userId } }),
      "PATCH",
      request,
      "security.users.update",
      adaptUserDirectoryRow,
    );
  }

  disable(userId: string, reason: string) {
    return this.write(
      generatedOperationPath("disable", { path: { userId } }),
      "POST",
      { reason },
      "security.users.disable",
      adaptDisableUserResult,
    );
  }

  activate(userId: string) {
    return this.write(
      generatedOperationPath("activateUser", { path: { id: userId } }),
      "POST",
      undefined,
      "security.users.activate",
      adaptUserDirectoryRow,
    );
  }

  assignRole(userId: string, roleId: string) {
    return this.write(
      generatedOperationPath("assignRole", { path: { userId } }),
      "POST",
      { roleId },
      "security.users.assign-role",
      adaptUserDirectoryRow,
    );
  }

  assignScope(userId: string, accessScopeId: string) {
    return this.write(
      generatedOperationPath("assignScope", { path: { userId } }),
      "POST",
      { accessScopeId },
      "security.users.assign-scope",
      adaptUserDirectoryRow,
    );
  }

  removeRole(userId: string, roleId: string) {
    return this.write(
      generatedOperationPath("removeRole", { path: { userId, roleId } }),
      "DELETE",
      undefined,
      "security.users.remove-role",
      adaptUserDirectoryRow,
    );
  }

  removeScope(userId: string, scopeId: string) {
    return this.write(
      generatedOperationPath("removeScope", { path: { userId, scopeId } }),
      "DELETE",
      undefined,
      "security.users.remove-scope",
      adaptUserDirectoryRow,
    );
  }

  revokeSessions(userId: string) {
    return this.write(
      generatedOperationPath("revokeSessions", { path: { userId } }),
      "POST",
      undefined,
      "security.users.revoke-sessions",
      (value) => {
        if (typeof value !== "object" || value === null) {
          throw new Error("Invalid revocation");
        }
        return value as { revokedRefreshTokens: number; revokedAt: string };
      },
    );
  }

  private write<T>(
    path: `/${string}`,
    method: "POST" | "PATCH" | "DELETE",
    body: unknown,
    operationKey: string,
    parseData: (value: unknown) => T,
  ) {
    return this.transport.request({
      operationKey,
      path,
      locale: this.locale(),
      method,
      parseData,
      retryMode: "none",
      ...(body === undefined
        ? {}
        : {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(body),
          }),
    });
  }
}

export async function loadUser(locale: ApiLocale, userId: string) {
  return (
    await apiRequest({
      operationKey: "security.users.detail",
      path: generatedOperationPath("getUser", { path: { id: userId } }),
      locale,
      parseData: adaptUserDirectoryRow,
      retryMode: "safe-read",
    })
  ).data;
}

export async function loadUserSessions(locale: ApiLocale, userId: string) {
  return (
    await apiRequest({
      operationKey: "security.users.sessions",
      path: generatedOperationPath("listUserSessions", {
        path: { id: userId },
      }),
      locale,
      parseData: (value) => {
        if (!Array.isArray(value)) throw new Error("Invalid session list");
        return Object.freeze(value.map(adaptUserSession));
      },
      retryMode: "safe-read",
    })
  ).data;
}

export const activateUser = (locale: ApiLocale, id: string) =>
  write(
    locale,
    generatedOperationPath("activateUser", { path: { id } }),
    "POST",
    undefined,
    parseUser,
  );

export async function loadUsers(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "security.users.list",
      path: generatedOperationPath("getUsers"),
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
    generatedOperationPath("createInternalUser"),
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
    generatedOperationPath("updateUser", { path: { userId: id } }),
    "PATCH",
    body,
    parseUser,
  );
export const disableUser = (locale: ApiLocale, id: string, reason: string) =>
  write(
    locale,
    generatedOperationPath("disable", { path: { userId: id } }),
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
    generatedOperationPath("assignRole", { path: { userId } }),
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
    generatedOperationPath("removeRole", { path: { userId, roleId } }),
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
    generatedOperationPath("assignScope", { path: { userId } }),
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
    generatedOperationPath("removeScope", { path: { userId, scopeId } }),
    "DELETE",
    undefined,
    parseUser,
  );

export interface EffectiveAccess {
  readonly userId: string;
  readonly ikalCompanyId: string;
  readonly effectivePermissions: readonly PermissionCode[];
  readonly resolvedScopes: readonly {
    readonly type: ScopeType;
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
      path: generatedOperationPath("effectiveAccess", { path: { userId } }),
      locale,
      parseData: (value) => {
        if (typeof value !== "object" || value === null)
          throw new Error("Invalid effective access");
        const v = value as Record<string, unknown>;
        if (
          typeof v["userId"] !== "string" ||
          typeof v["ikalCompanyId"] !== "string" ||
          !Array.isArray(v["effectivePermissions"]) ||
          !Array.isArray(v["resolvedScopes"])
        )
          throw new Error("Invalid effective access");
        return {
          userId: v["userId"],
          ikalCompanyId: v["ikalCompanyId"],
          effectivePermissions: knownPermissionCodes(
            v["effectivePermissions"].filter(
              (x): x is string => typeof x === "string",
            ),
          ),
          resolvedScopes: v["resolvedScopes"].map((x) => parseScopeRecord(x)),
        };
      },
      retryMode: "safe-read",
    })
  ).data;
}
export const revokeUserSessions = (locale: ApiLocale, userId: string) =>
  write(
    locale,
    generatedOperationPath("revokeSessions", { path: { userId } }),
    "POST",
    undefined,
    (value) => {
      if (typeof value !== "object" || value === null)
        throw new Error("Invalid revocation");
      return value as { revokedRefreshTokens: number; revokedAt: string };
    },
  );
