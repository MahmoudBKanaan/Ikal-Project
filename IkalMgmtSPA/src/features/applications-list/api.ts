import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { adaptApplicationQueuePage, type ApplicationFilters } from "./model";

export class ApplicationsListClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  search(filters: ApplicationFilters) {
    return this.transport.request({
      operationKey: "recruitment.applications.search",
      path: generatedOperationPath("searchRecruitmentApplications", {
        query: queueQuery(filters),
      }),
      locale: this.locale(),
      method: "GET",
      parseData: adaptApplicationQueuePage,
      retryMode: "safe-read",
    });
  }
}

export async function loadApplications(
  locale: ApiLocale,
  filters: ApplicationFilters,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "recruitment.applications.search",
      path: generatedOperationPath("searchRecruitmentApplications", {
        query: queueQuery(filters),
      }),
      locale,
      parseData: adaptApplicationQueuePage,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

function queueQuery(filters: ApplicationFilters) {
  return {
    jobPostId: filters.jobPostId,
    status: filters.status,
    hasCv: filters.hasCv,
    cvScanStatus: filters.cvScanStatus,
    hasInterview: filters.hasInterview,
    interviewStatus: filters.interviewStatus,
    page: filters.page,
    size: filters.size,
    sortBy: "submittedAt",
    sortDirection: "DESC",
  };
}
