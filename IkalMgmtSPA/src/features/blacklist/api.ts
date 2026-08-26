import { apiRequest, dangerousApiMutation } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptBlacklistCase,
  adaptBlacklistCases,
  type BlacklistAction,
  type BlacklistCase,
  type BlacklistStatus,
  type BlacklistWriteInput,
} from "./model";

export async function loadBlacklistCases(
  locale: ApiLocale,
  filters: {
    readonly customerId?: string | null;
    readonly scopeType?: string | null;
    readonly scopeId?: string | null;
    readonly status?: BlacklistStatus | null;
  },
  signal?: AbortSignal,
): Promise<readonly BlacklistCase[]> {
  const query = new URLSearchParams();
  if (filters.customerId) query.set("customerId", filters.customerId);
  if (filters.scopeType) query.set("scopeType", filters.scopeType);
  if (filters.scopeId) query.set("scopeId", filters.scopeId);
  if (filters.status) query.set("status", filters.status);
  return (
    await apiRequest({
      operationKey: "blacklist.cases.list",
      path: generatedOperationPath("blacklistCases", { query }),
      locale,
      parseData: adaptBlacklistCases,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function loadBlacklistCase(
  locale: ApiLocale,
  id: string,
  signal?: AbortSignal,
): Promise<BlacklistCase> {
  return (
    await apiRequest({
      operationKey: "blacklist.cases.detail",
      path: generatedOperationPath("blacklistCase", { path: { id } }),
      locale,
      parseData: adaptBlacklistCase,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}

export async function createBlacklistCase(
  locale: ApiLocale,
  input: BlacklistWriteInput,
): Promise<BlacklistCase> {
  return (
    await dangerousApiMutation({
      operationKey: "blacklist.cases.create",
      path: generatedOperationPath("createBlacklist"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
      parseData: adaptBlacklistCase,
      replayProtection: {
        kind: "idempotency-key",
        value: crypto.randomUUID(),
      },
    })
  ).data;
}

export async function updateBlacklistDraft(
  locale: ApiLocale,
  id: string,
  input: BlacklistWriteInput,
): Promise<BlacklistCase> {
  return (
    await dangerousApiMutation({
      operationKey: "blacklist.cases.update",
      path: generatedOperationPath("updateBlacklist", { path: { id } }),
      locale,
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(input),
      parseData: adaptBlacklistCase,
      replayProtection: {
        kind: "idempotency-key",
        value: crypto.randomUUID(),
      },
    })
  ).data;
}

export async function runBlacklistAction(
  locale: ApiLocale,
  id: string,
  action: Exclude<BlacklistAction, "draft">,
  reason: string,
): Promise<BlacklistCase> {
  const operationId =
    action === "activate"
      ? "activateBlacklist"
      : action === "expire"
        ? "expireBlacklist"
        : "restoreBlacklist";
  return (
    await dangerousApiMutation({
      operationKey: `blacklist.cases.${action}`,
      path: generatedOperationPath(operationId, { path: { id } }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ reason }),
      parseData: adaptBlacklistCase,
      replayProtection: {
        kind: "idempotency-key",
        value: crypto.randomUUID(),
      },
    })
  ).data;
}
