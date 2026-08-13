import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptAuditEventDetail,
  adaptAuditEventList,
  type AuditViewerSearchInput,
} from "./model";

export async function loadAuditEvents(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "audit.events.list",
      path: "/api/v1/audit/events?limit=100&offset=0",
      locale,
      parseData: adaptAuditEventList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
export async function searchAuditEvents(
  locale: ApiLocale,
  input: AuditViewerSearchInput,
  signal?: AbortSignal,
) {
  const body = {
    action: input.action || null,
    resourceType: input.resourceType || null,
    requestId: input.requestId || null,
    createdFrom: input.createdFrom
      ? new Date(input.createdFrom).toISOString()
      : null,
    createdTo: input.createdTo ? new Date(input.createdTo).toISOString() : null,
    limit: 100,
    offset: 0,
  };
  return (
    await apiRequest({
      operationKey: "audit.events.search",
      path: "/api/v1/audit/events/search",
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      parseData: adaptAuditEventList,
      retryMode: "none",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
export async function loadAuditEventDetail(locale: ApiLocale, id: string) {
  return (
    await apiRequest({
      operationKey: "audit.events.detail",
      path: `/api/v1/audit/events/${encodeURIComponent(id)}`,
      locale,
      parseData: adaptAuditEventDetail,
      retryMode: "safe-read",
    })
  ).data;
}
