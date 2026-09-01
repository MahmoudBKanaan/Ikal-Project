import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptSecurityEvent, adaptSecurityEventList } from "./model";

export async function loadSecurityEvents(
  locale: ApiLocale,
  filters: {
    riskLevel: string | null;
    eventType: string | null;
    status: string | null;
  },
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "audit.security-events.list",
      path: generatedOperationPath("listSecurityEvents", {
        query: { ...filters, limit: 100, offset: 0 },
      }),
      locale,
      parseData: adaptSecurityEventList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
export async function loadSecurityEvent(locale: ApiLocale, id: string) {
  return (
    await apiRequest({
      operationKey: "audit.security-events.detail",
      path: generatedOperationPath("getSecurityEvent", { path: { id } }),
      locale,
      parseData: adaptSecurityEvent,
      retryMode: "safe-read",
    })
  ).data;
}
export async function resolveSecurityEvent(
  locale: ApiLocale,
  id: string,
  reason: string,
) {
  return (
    await apiRequest({
      operationKey: "audit.security-events.resolve",
      path: generatedOperationPath("resolveSecurityEvent", { path: { id } }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ reason }),
      idempotencyKey: crypto.randomUUID(),
      parseData: adaptSecurityEvent,
      retryMode: "none",
    })
  ).data;
}
