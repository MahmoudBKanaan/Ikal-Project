import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  adaptEmployeeForm,
  type CreateEmployeeCommand,
  type UpdateEmployeeCommand,
} from "./model";
import type { EmployeeRelationshipOptions } from "./relationship-options";

export async function loadEmployeeForm(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.edit",
      path: `/api/v1/hr/employees/${encodeURIComponent(employeeId)}`,
      locale,
      parseData: adaptEmployeeForm,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

async function writeEmployee(
  locale: ApiLocale,
  path: `/${string}`,
  method: "POST" | "PATCH",
  body: CreateEmployeeCommand | UpdateEmployeeCommand,
) {
  return (
    await apiRequest({
      operationKey:
        method === "POST" ? "hr.employees.create" : "hr.employees.update",
      path,
      locale,
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      parseData: adaptEmployeeForm,
      retryMode: "none",
    })
  ).data;
}

export function createEmployee(locale: ApiLocale, body: CreateEmployeeCommand) {
  return writeEmployee(locale, "/api/v1/hr/employees", "POST", body);
}

export function updateEmployee(
  locale: ApiLocale,
  employeeId: string,
  body: UpdateEmployeeCommand,
) {
  return writeEmployee(
    locale,
    `/api/v1/hr/employees/${encodeURIComponent(employeeId)}`,
    "PATCH",
    body,
  );
}

export async function loadEmployeeRelationshipOptions(
  locale: ApiLocale,
  companyId: string,
  signal?: AbortSignal,
): Promise<EmployeeRelationshipOptions> {
  const suffix = `ikalCompanyId=${encodeURIComponent(companyId)}`;
  const parse = (value: unknown) => {
    const list =
      typeof value === "object" && value !== null && "content" in value
        ? (value as { readonly content: unknown }).content
        : value;
    if (!Array.isArray(list)) throw new Error("Invalid relationship options");
    return Array.from(list as readonly unknown[]);
  };
  const [legalEntities, brands] = await Promise.all([
    apiRequest({
      operationKey: "hr.employee-options.legal-entities",
      path: `/api/v1/legal-entities?${suffix}`,
      locale,
      parseData: parse,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }),
    apiRequest({
      operationKey: "hr.employee-options.brands",
      path: `/api/v1/brands?${suffix}`,
      locale,
      parseData: parse,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }),
  ]);
  const option = (value: unknown, kind: "legal" | "brand") => {
    if (typeof value !== "object" || value === null)
      throw new Error("Invalid relationship option");
    const source = value as Record<string, unknown>;
    const id = source["id"];
    const labelAr = kind === "legal" ? source["legalNameAr"] : source["nameAr"];
    const labelEn = kind === "legal" ? source["legalNameEn"] : source["nameEn"];
    if (
      typeof id !== "string" ||
      typeof labelAr !== "string" ||
      typeof labelEn !== "string"
    )
      throw new Error("Invalid relationship option");
    return {
      id,
      labelAr,
      labelEn,
      active: source["status"] === "ACTIVE",
      parentId: null,
    };
  };
  return {
    legalEntities: legalEntities.data.map((value) => option(value, "legal")),
    brands: brands.data.map((value) => option(value, "brand")),
    outlets: [],
  };
}
