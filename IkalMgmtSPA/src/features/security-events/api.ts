import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptSecurityEvent, adaptSecurityEventList } from "./model";

export async function loadSecurityEvents(
  locale: ApiLocale,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "audit.security-events.list",
      path: "/api/v1/audit/security-events?limit=100&offset=0",
      locale,
      parseData: adaptSecurityEventList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
export async function searchSecurityEvents(
  locale: ApiLocale,
  risk: string | null,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "audit.security-events.search",
      path: "/api/v1/audit/security-events/search",
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ riskLevel: risk, limit: 100, offset: 0 }),
      parseData: adaptSecurityEventList,
      retryMode: "none",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function resolveSecurityEvent(locale: ApiLocale, id: string) {
  return (
    await apiRequest({
      operationKey: "audit.security-events.resolve",
      path: `/api/v1/audit/security-events/${encodeURIComponent(id)}/resolve`,
      locale,
      method: "POST",
      parseData: adaptSecurityEvent,
      retryMode: "none",
    })
  ).data;
}
