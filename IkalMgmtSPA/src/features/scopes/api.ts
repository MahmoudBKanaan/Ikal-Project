import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { adaptAccessScopeListItem } from "./model";
import { adaptScopeAssignmentResult } from "./mutation-safety";

export class ScopesClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  list(query = "") {
    const normalized = query.trim();
    return this.transport.request({
      operationKey: "security.scopes.list",
      path: `/api/v1/security/scopes${
        normalized === "" ? "" : `?q=${encodeURIComponent(normalized)}`
      }`,
      locale: this.locale(),
      method: "GET",
      parseData: adaptAccessScopeList,
      retryMode: "safe-read",
    });
  }

  assignToUser(userId: string, accessScopeId: string) {
    return this.transport.request({
      operationKey: "security.scopes.assign-user",
      path: `/api/v1/security/users/${encodeURIComponent(userId)}/scopes`,
      locale: this.locale(),
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ accessScopeId }),
      parseData: adaptScopeAssignmentResult,
      retryMode: "none",
    });
  }

  removeFromUser(userId: string, accessScopeId: string) {
    return this.transport.request({
      operationKey: "security.scopes.remove-user",
      path: `/api/v1/security/users/${encodeURIComponent(userId)}/scopes/${encodeURIComponent(accessScopeId)}`,
      locale: this.locale(),
      method: "DELETE",
      parseData: adaptScopeAssignmentResult,
      retryMode: "none",
    });
  }
}

function adaptAccessScopeList(value: unknown) {
  if (!Array.isArray(value)) throw new Error("Invalid access scope list");
  return Object.freeze(value.map(adaptAccessScopeListItem));
}

export async function loadScopes(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "security.scopes.list",
      path: "/api/v1/security/scopes",
      locale,
      parseData: adaptAccessScopeList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

async function scopeWrite(
  locale: ApiLocale,
  userId: string,
  scopeId: string,
  method: "POST" | "DELETE",
) {
  return (
    await apiRequest({
      operationKey: `security.scopes.${method.toLowerCase()}`,
      path:
        method === "POST"
          ? `/api/v1/security/users/${encodeURIComponent(userId)}/scopes`
          : `/api/v1/security/users/${encodeURIComponent(userId)}/scopes/${encodeURIComponent(scopeId)}`,
      locale,
      method,
      ...(method === "POST"
        ? {
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ accessScopeId: scopeId }),
          }
        : {}),
      parseData: adaptScopeAssignmentResult,
      retryMode: "none",
    })
  ).data;
}
export const assignScopeToUser = (
  locale: ApiLocale,
  userId: string,
  scopeId: string,
) => scopeWrite(locale, userId, scopeId, "POST");
export const removeScopeFromUser = (
  locale: ApiLocale,
  userId: string,
  scopeId: string,
) => scopeWrite(locale, userId, scopeId, "DELETE");
