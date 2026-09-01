import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptEmployeeForm,
  type CreateEmployeeCommand,
  type UpdateEmployeeCommand,
} from "./model";
import { loadCostCentres, loadDepartments } from "@features/organization/api";
import type { EmployeeRelationshipOptions } from "./relationship-options";
import {
  adaptEmployeeCreationOrchestration,
  toEmployeeCreationRequest,
  type EmployeeCreationCommand,
} from "./orchestration";

export async function loadEmployeeForm(
  locale: ApiLocale,
  employeeId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.edit",
      path: generatedOperationPath("getEmployee", { path: { id: employeeId } }),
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
  return writeEmployee(
    locale,
    generatedOperationPath("createEmployee"),
    "POST",
    body,
  );
}

export function updateEmployee(
  locale: ApiLocale,
  employeeId: string,
  body: UpdateEmployeeCommand,
) {
  return writeEmployee(
    locale,
    generatedOperationPath("updateEmployee", { path: { id: employeeId } }),
    "PATCH",
    body,
  );
}

export async function orchestrateEmployeeCreation(
  locale: ApiLocale,
  command: EmployeeCreationCommand,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.creation-orchestration",
      path: generatedOperationPath("orchestrateEmployeeCreation"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(toEmployeeCreationRequest(command)),
      parseData: adaptEmployeeCreationOrchestration,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}

export async function resumeEmployeeCreation(
  locale: ApiLocale,
  employeeId: string,
  command: EmployeeCreationCommand,
) {
  return (
    await apiRequest({
      operationKey: "hr.employees.creation-orchestration.resume",
      path: generatedOperationPath("resumeEmployeeCreation", {
        path: { id: employeeId },
      }),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(toEmployeeCreationRequest(command)),
      parseData: adaptEmployeeCreationOrchestration,
      retryMode: "none",
      idempotencyKey: crypto.randomUUID(),
    })
  ).data;
}

export async function loadEmployeeRelationshipOptions(
  locale: ApiLocale,
  companyId: string,
  signal?: AbortSignal,
): Promise<EmployeeRelationshipOptions> {
  const parse = (value: unknown) => {
    const list =
      typeof value === "object" && value !== null && "content" in value
        ? (value as { readonly content: unknown }).content
        : value;
    if (!Array.isArray(list)) throw new Error("Invalid relationship options");
    return Array.from(list as readonly unknown[]);
  };
  const [
    legalEntities,
    brands,
    outlets,
    departments,
    costCentres,
    roles,
    accessScopes,
  ] = await Promise.all([
    apiRequest({
      operationKey: "hr.employee-options.legal-entities",
      path: generatedOperationPath("searchLegalEntities", {
        query: { ikalCompanyId: companyId },
      }),
      locale,
      parseData: parse,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }).catch(() => ({ data: [] as unknown[] })),
    apiRequest({
      operationKey: "hr.employee-options.brands",
      path: generatedOperationPath("searchBrands", {
        query: { ikalCompanyId: companyId },
      }),
      locale,
      parseData: parse,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }).catch(() => ({ data: [] as unknown[] })),
    apiRequest({
      operationKey: "hr.employee-options.outlets",
      path: generatedOperationPath("searchOutlets", {
        query: { ikalCompanyId: companyId },
      }),
      locale,
      parseData: parse,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }).catch(() => ({ data: [] as unknown[] })),
    loadDepartments(locale, signal).catch(() => []),
    loadCostCentres(locale, signal).catch(() => []),
    apiRequest({
      operationKey: "hr.employee-options.roles",
      path: generatedOperationPath("getRoles"),
      locale,
      parseData: parse,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }).catch(() => ({ data: [] as unknown[] })),
    apiRequest({
      operationKey: "hr.employee-options.access-scopes",
      path: generatedOperationPath("listAccessScopes"),
      locale,
      parseData: parse,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }).catch(() => ({ data: [] as unknown[] })),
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
  const unit = (item: {
    readonly id: string;
    readonly name: { readonly en: string; readonly ar: string };
    readonly status: string;
    readonly parentId: string | null;
  }) => ({
    id: item.id,
    labelAr: item.name.ar,
    labelEn: item.name.en,
    active: item.status === "ACTIVE",
    parentId: item.parentId,
  });
  const named = (value: unknown, statusField = true) => {
    if (typeof value !== "object" || value === null)
      throw new Error("Invalid named relationship option");
    const source = value as Record<string, unknown>;
    if (
      typeof source["id"] !== "string" ||
      typeof source["nameAr"] !== "string" ||
      typeof source["nameEn"] !== "string"
    )
      throw new Error("Invalid named relationship option");
    return {
      id: source["id"],
      labelAr: source["nameAr"],
      labelEn: source["nameEn"],
      active: !statusField || source["status"] === "ACTIVE",
      parentId: null,
    };
  };
  return {
    legalEntities: legalEntities.data.map((value) => option(value, "legal")),
    brands: brands.data.map((value) => option(value, "brand")),
    outlets: outlets.data.map((value) => named(value)),
    departments: departments.map(unit),
    costCentres: costCentres.map(unit),
    roles: roles.data.map((value) => named(value)),
    accessScopes: accessScopes.data.map((value) => named(value, false)),
  };
}
