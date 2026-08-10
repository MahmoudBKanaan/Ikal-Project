import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptHrRequest, adaptHrRequestList } from "./model";

export async function loadHrRequests(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "hr.requests.list",
      path: "/api/v1/hr/requests",
      locale,
      parseData: adaptHrRequestList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function decideHrRequest(
  locale: ApiLocale,
  requestId: string,
  decision: "approve" | "reject",
) {
  return (
    await apiRequest({
      operationKey: `hr.requests.${decision}`,
      path: `/api/v1/hr/requests/${encodeURIComponent(requestId)}/${decision}`,
      locale,
      method: "POST",
      parseData: adaptHrRequest,
      retryMode: "none",
    })
  ).data;
}
