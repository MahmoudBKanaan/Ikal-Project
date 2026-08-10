import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { HttpTransport } from "@shared/api/client/transport";
import { apiRequest } from "@shared/api/client/request";
import { adaptApplicationListItem, type ApplicationFilters } from "./model";

export class ApplicationsListClient {
  constructor(
    private readonly transport: HttpTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  search(filters: ApplicationFilters) {
    const parameters = new URLSearchParams();
    if (filters.jobPostId !== null)
      parameters.set("jobPostId", filters.jobPostId);
    if (filters.status !== null) parameters.set("status", filters.status);
    const query = parameters.toString();
    return this.transport.request({
      operationKey: "recruitment.applications.search",
      path: `/api/v1/recruitment/applications${query === "" ? "" : `?${query}`}`,
      locale: this.locale(),
      method: "GET",
      parseData: adaptApplicationList,
      retryMode: "safe-read",
    });
  }
}

function adaptApplicationList(value: unknown) {
  if (!Array.isArray(value)) throw new Error("Invalid application list");
  return Object.freeze(value.map(adaptApplicationListItem));
}

export async function loadApplications(
  locale: ApiLocale,
  filters: ApplicationFilters,
  signal?: AbortSignal,
) {
  const parameters = new URLSearchParams();
  if (filters.jobPostId !== null)
    parameters.set("jobPostId", filters.jobPostId);
  if (filters.status !== null) parameters.set("status", filters.status);
  const query = parameters.toString();
  return (
    await apiRequest({
      operationKey: "recruitment.applications.search",
      path: `/api/v1/recruitment/applications${query === "" ? "" : `?${query}`}`,
      locale,
      parseData: adaptApplicationList,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
