import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptEmployeeListPage,
  validateEmployeeListFilters,
  type EmployeeListFilters,
} from "./model";

export async function loadEmployees(
  locale: ApiLocale,
  filters: EmployeeListFilters,
  signal?: AbortSignal,
) {
  const validated = validateEmployeeListFilters(filters);
  const query = new URLSearchParams({
    page: String(validated.page),
    size: String(validated.size),
  });
  if (validated.legalEntityId)
    query.set("legalEntityId", validated.legalEntityId);
  if (validated.departmentId) query.set("departmentId", validated.departmentId);
  if (validated.brandId) query.set("brandId", validated.brandId);
  if (validated.outletId) query.set("outletId", validated.outletId);
  if (validated.status) query.set("status", validated.status);
  if (validated.documentExpiry)
    query.set("documentExpiry", validated.documentExpiry);
  if (validated.query) query.set("q", validated.query);
  return (
    await apiRequest({
      operationKey: "hr.employees.list",
      path: generatedOperationPath("searchEmployees", { query }),
      locale,
      parseData: adaptEmployeeListPage,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
