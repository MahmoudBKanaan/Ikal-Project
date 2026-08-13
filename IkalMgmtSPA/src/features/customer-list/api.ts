import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptCustomerListPage } from "./model";

export interface CustomerSearchParameters {
  readonly query: string;
  readonly status: string | null;
  readonly page: number;
  readonly size: number;
}

export async function loadCustomers(
  locale: ApiLocale,
  parameters: CustomerSearchParameters,
  signal?: AbortSignal,
) {
  const query = new URLSearchParams({
    page: String(parameters.page),
    size: String(parameters.size),
  });
  if (parameters.query.trim() !== "")
    query.set("query", parameters.query.trim());
  if (parameters.status !== null) query.set("status", parameters.status);
  return (
    await apiRequest({
      operationKey: "customers.search",
      path: `/api/v1/customers?${query.toString()}`,
      locale,
      parseData: adaptCustomerListPage,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
