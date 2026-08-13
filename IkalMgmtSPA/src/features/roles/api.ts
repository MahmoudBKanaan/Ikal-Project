import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import {
  adaptPermissionCatalogueItem,
  adaptRoleDetail,
  adaptRoleListItem,
} from "./model";

export interface CreateRoleRequest {
  readonly ikalCompanyId: string;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string | null;
}

export interface UpdateRoleRequest {
  readonly nameEn?: string;
  readonly nameAr?: string | null;
  readonly status?: "ACTIVE" | "INACTIVE";
  readonly statusReason?: string | null;
}

export class RolesClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  create(request: CreateRoleRequest) {
    return this.write(
      "/api/v1/security/roles",
      "POST",
      request,
      "security.roles.create",
    );
  }

  update(id: string, request: UpdateRoleRequest) {
    return this.write(
      `/api/v1/security/roles/${encodeURIComponent(id)}`,
      "PATCH",
      request,
      "security.roles.update",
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
}

export async function loadRoles(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "security.roles.list",
      path: "/api/v1/security/roles",
      locale,
      parseData: (value) => {
        if (!Array.isArray(value)) throw new Error("Invalid role list");
        return Object.freeze(value.map(adaptRoleListItem));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
export async function loadPermissions(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "security.permissions.list",
      path: "/api/v1/security/permissions",
      locale,
      parseData: (v) => {
        if (!Array.isArray(v)) throw new Error("Invalid permissions");
        return v.map(adaptPermissionCatalogueItem);
      },
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function loadRoleDetail(locale: ApiLocale, id: string) {
  return (
    await apiRequest({
      operationKey: "security.roles.detail",
      path: `/api/v1/security/roles/${encodeURIComponent(id)}`,
      locale,
      parseData: adaptRoleDetail,
      retryMode: "safe-read",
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
          ? `/api/v1/security/roles/${encodeURIComponent(roleId)}/permissions`
          : `/api/v1/security/roles/${encodeURIComponent(roleId)}/permissions/${encodeURIComponent(permissionId)}`,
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
    })
  ).data;
}
export const assignRolePermission = (l: ApiLocale, r: string, p: string) =>
  permissionWrite(l, r, p, "POST");
export const removeRolePermission = (l: ApiLocale, r: string, p: string) =>
  permissionWrite(l, r, p, "DELETE");
