import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  generatedOperationPath,
  type GeneratedSchema,
} from "@shared/api/adapters/generated-operations";
import {
  adaptPermissionCatalogueItem,
  adaptRoleDetail,
  adaptRoleListItem,
} from "./model";

export type CreateRoleRequest = GeneratedSchema<"CreateRoleRequest">;
export type UpdateRoleRequest = GeneratedSchema<"UpdateRoleRequest">;

export class RolesClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  create(request: CreateRoleRequest) {
    return this.write(
      generatedOperationPath("createRole"),
      "POST",
      request,
      "security.roles.create",
    );
  }

  update(id: string, request: UpdateRoleRequest) {
    return this.write(
      generatedOperationPath("updateRole", { path: { id } }),
      "PATCH",
      request,
      "security.roles.update",
    );
  }

  activate(id: string) {
    return this.lifecycle(
      generatedOperationPath("activateRole", { path: { id } }),
      "security.roles.activate",
    );
  }

  deactivate(id: string) {
    return this.lifecycle(
      generatedOperationPath("deactivateRole", { path: { id } }),
      "security.roles.deactivate",
    );
  }

  private write(
    path: `/${string}`,
    method: "POST" | "PATCH",
    body: unknown,
    operationKey: string,
  ) {
    return this.transport.request({
      operationKey,
      path,
      locale: this.locale(),
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      parseData: adaptRoleListItem,
      retryMode: "none",
    });
  }

  private lifecycle(path: `/${string}`, operationKey: string) {
    return this.transport.request({
      operationKey,
      path,
      locale: this.locale(),
      method: "POST",
      parseData: adaptRoleListItem,
      retryMode: "none",
    });
  }
}

export async function loadRoles(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "security.roles.list",
      path: generatedOperationPath("getRoles"),
      locale,
      parseData: (value) => {
        const content = collectionContent(value);
        if (!Array.isArray(content)) throw new Error("Invalid role list");
        return Object.freeze(content.map(adaptRoleListItem));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function createRole(
  locale: ApiLocale,
  request: CreateRoleRequest,
) {
  return (
    await apiRequest({
      operationKey: "security.roles.create",
      path: generatedOperationPath("createRole"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      parseData: adaptRoleListItem,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}

export async function updateRole(
  locale: ApiLocale,
  id: string,
  request: UpdateRoleRequest,
) {
  return (
    await apiRequest({
      operationKey: "security.roles.update",
      path: generatedOperationPath("updateRole", { path: { id } }),
      locale,
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      parseData: adaptRoleListItem,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}
export async function loadPermissions(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "security.permissions.list",
      path: generatedOperationPath("getPermissions"),
      locale,
      parseData: (v) => {
        const content = collectionContent(v);
        if (!Array.isArray(content)) throw new Error("Invalid permissions");
        return content.map(adaptPermissionCatalogueItem);
      },
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function loadRoleDetail(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "security.roles.detail",
      path: generatedOperationPath("getRole", { path: { id } }),
      locale,
      parseData: adaptRoleDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
async function permissionWrite(
  locale: ApiLocale,
  roleId: string,
  permissionId: string,
  method: "POST" | "DELETE",
) {
  return (
    await apiRequest({
      operationKey: `security.roles.permissions.${method.toLowerCase()}`,
      path:
        method === "POST"
          ? generatedOperationPath("assignRolePermission", {
              path: { id: roleId },
            })
          : generatedOperationPath("removeRolePermission", {
              path: { id: roleId, permissionId },
            }),
      locale,
      method,
      ...(method === "POST"
        ? {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ permissionId }),
          }
        : {}),
      parseData: adaptRoleDetail,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}
export const assignRolePermission = (l: ApiLocale, r: string, p: string) =>
  permissionWrite(l, r, p, "POST");
export const removeRolePermission = (l: ApiLocale, r: string, p: string) =>
  permissionWrite(l, r, p, "DELETE");

async function roleLifecycle(
  locale: ApiLocale,
  id: string,
  operationId: "activateRole" | "deactivateRole",
) {
  return (
    await apiRequest({
      operationKey: `security.roles.${operationId}`,
      path: generatedOperationPath(operationId, { path: { id } }),
      locale,
      method: "POST",
      parseData: adaptRoleListItem,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}
export const activateRole = (locale: ApiLocale, id: string) =>
  roleLifecycle(locale, id, "activateRole");
export const deactivateRole = (locale: ApiLocale, id: string) =>
  roleLifecycle(locale, id, "deactivateRole");
