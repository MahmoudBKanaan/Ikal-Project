import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptEmployeeDetail } from "./model";

export async function loadEmployeeDetail(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.detail",
      path: `/api/v1/hr/employees/${encodeURIComponent(employeeId)}`,
      locale,
      parseData: adaptEmployeeDetail,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
