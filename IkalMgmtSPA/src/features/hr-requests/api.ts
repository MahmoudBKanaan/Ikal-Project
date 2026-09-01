import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptHrRequest,
  adaptHrRequestDetail,
  adaptHrRequestList,
} from "./model";

export async function loadHrRequests(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "hr.requests.list",
      path: generatedOperationPath("searchHRRequests"),
      locale,
      parseData: adaptHrRequestList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadHrRequestDetail(
  locale: ApiLocale,
  requestId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.requests.detail",
      path: generatedOperationPath("getHRRequest", { path: { id: requestId } }),
      locale,
      parseData: adaptHrRequestDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function sendHrRequestMessage(
  locale: ApiLocale,
  requestId: string,
  body: string,
) {
  return apiRequest({
    operationKey: "hr.requests.message",
    path: generatedOperationPath("createHRRequestMessage", {
      path: { id: requestId },
    }),
    locale,
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ body }),
    parseData: adaptHrRequestDetail,
    retryMode: "none",
    idempotencyKey: crypto.randomUUID(),
  });
}

export async function decideHrRequest(
  locale: ApiLocale,
  requestId: string,
  decision: "approve" | "reject",
  reason: string,
) {
  return (
    await apiRequest({
      operationKey: `hr.requests.${decision}`,
      path: generatedOperationPath(
        decision === "approve" ? "approveHRRequest" : "rejectHRRequest",
        { path: { id: requestId } },
      ),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ reason }),
      parseData: adaptHrRequest,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}
