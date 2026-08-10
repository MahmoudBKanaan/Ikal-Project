import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptEmployeeListItem } from "./model";

export async function loadEmployees(locale: ApiLocale, signal?: AbortSignal) {
  return (
    await apiRequest({
      operationKey: "hr.employees.list",
      path: "/api/v1/hr/employees",
      locale,
      parseData: (value) => {
        if (!Array.isArray(value)) throw new Error("Invalid employee list");
        return Object.freeze(value.map(adaptEmployeeListItem));
      },
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
