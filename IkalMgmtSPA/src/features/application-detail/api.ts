import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptApplicationDetail,
  adaptApplicationStatusChangeResult,
  type ApplicationStatus,
} from "./model";

export async function loadApplicationDetail(
  locale: ApiLocale,
  applicationId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.detail",
      path: `/api/v1/recruitment/applications/${encodeURIComponent(applicationId)}`,
      locale,
      parseData: adaptApplicationDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function changeApplicationStatusRequest(
  locale: ApiLocale,
  applicationId: string,
  status: ApplicationStatus,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.change-status",
      path: `/api/v1/recruitment/applications/${encodeURIComponent(applicationId)}/status`,
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ status }),
      parseData: adaptApplicationStatusChangeResult,
      retryMode: "none",
    })
  ).data;
}
