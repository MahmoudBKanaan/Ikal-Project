import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { collectionContent } from "@shared/api/adapters/collection";
import { adaptAccessScopeListItem } from "./model";
import { adaptScopeAssignmentResult } from "./mutation-safety";

export class ScopesClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  get(id: string) {
    return this.transport.request({
      operationKey: "security.scopes.detail",
      path: generatedOperationPath("getScope", { path: { id } }),
      locale: this.locale(),
      method: "GET",
      parseData: adaptAccessScopeListItem,
      retryMode: "safe-read",
    });
  }

  list(query = "") {
    const normalized = query.trim();
    return this.transport.request({
      operationKey: "security.scopes.list",
      path: generatedOperationPath(
        "listAccessScopes",
        normalized === "" ? {} : { query: { q: normalized } },
      ),
      locale: this.locale(),
      method: "GET",
      parseData: adaptAccessScopeList,
      retryMode: "safe-read",
    });
  }

  assignToUser(userId: string, accessScopeId: string) {
    return this.transport.request({
      operationKey: "security.scopes.assign-user",
      path: generatedOperationPath("assignScope", { path: { userId } }),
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
      path: generatedOperationPath("removeScope", {
        path: { userId, scopeId: accessScopeId },
      }),
      locale: this.locale(),
      method: "DELETE",
      parseData: adaptScopeAssignmentResult,
      retryMode: "none",
    });
  }
}

function adaptAccessScopeList(value: unknown) {
  const content = collectionContent(value);
  if (!Array.isArray(content)) throw new Error("Invalid access scope list");
  return Object.freeze(content.map(adaptAccessScopeListItem));
}

export async function loadScopeDetail(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "security.scopes.detail",
      path: generatedOperationPath("getScope", { path: { id } }),
      locale,
      parseData: adaptAccessScopeListItem,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadScopes(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "security.scopes.list",
      path: generatedOperationPath("listAccessScopes"),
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
          ? generatedOperationPath("assignScope", { path: { userId } })
          : generatedOperationPath("removeScope", {
              path: { userId, scopeId },
            }),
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
