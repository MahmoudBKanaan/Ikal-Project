import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { collectionContent } from "@shared/api/adapters/collection";
import {
  adaptCostCentre,
  adaptDepartment,
  adaptOrganizationUnitList,
  type OrganizationUnit,
} from "./model";

export async function loadDepartments(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<readonly OrganizationUnit[]> {
  return (
    await apiRequest({
      operationKey: "organization.departments.list",
      path: generatedOperationPath("getDepartments"),
      locale,
      parseData: (value) =>
        adaptOrganizationUnitList(collectionContent(value), "department"),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadCostCentres(
  locale: ApiLocale,
  signal?: AbortSignal,
): Promise<readonly OrganizationUnit[]> {
  return (
    await apiRequest({
      operationKey: "organization.cost-centres.list",
      path: generatedOperationPath("getCostCentres"),
      locale,
      parseData: (value) =>
        adaptOrganizationUnitList(collectionContent(value), "cost-centre"),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

export async function loadDepartmentDetail(locale: ApiLocale, id: string) {
  return (
    await apiRequest({
      operationKey: "organization.departments.detail",
      path: generatedOperationPath("getDepartment", { path: { id } }),
      locale,
      parseData: adaptDepartment,
      retryMode: "safe-read",
    })
  ).data;
}

export async function loadCostCentreDetail(locale: ApiLocale, id: string) {
  return (
    await apiRequest({
      operationKey: "organization.cost-centres.detail",
      path: generatedOperationPath("getCostCentre", { path: { id } }),
      locale,
      parseData: adaptCostCentre,
      retryMode: "safe-read",
    })
  ).data;
}

export async function createDepartment(
  locale: ApiLocale,
  body: {
    readonly ikalCompanyId: string;
    readonly legalEntityId: string;
    readonly brandId: string;
    readonly code: string;
    readonly nameEn: string;
    readonly nameAr: string;
  },
) {
  return (
    await apiRequest({
      operationKey: "organization.departments.create",
      path: generatedOperationPath("createDepartment"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      parseData: adaptDepartment,
      retryMode: "none",
    })
  ).data;
}

export async function createCostCentre(
  locale: ApiLocale,
  body: {
    readonly legalEntityId: string;
    readonly brandId: string;
    readonly code: string;
    readonly nameEn: string;
    readonly nameAr: string;
  },
) {
  return (
    await apiRequest({
      operationKey: "organization.cost-centres.create",
      path: generatedOperationPath("createCostCentre"),
      locale,
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      parseData: adaptCostCentre,
      retryMode: "none",
    })
  ).data;
}

async function lifecycle(
  locale: ApiLocale,
  operationId:
    | "activateDepartment"
    | "deactivateDepartment"
    | "activateCostCentre"
    | "deactivateCostCentre",
  id: string,
  parse: typeof adaptDepartment | typeof adaptCostCentre,
) {
  return (
    await apiRequest({
      operationKey: `organization.lifecycle.${operationId}`,
      path: generatedOperationPath(operationId, { path: { id } }),
      locale,
      method: "POST",
      parseData: parse,
      retryMode: "none",
    })
  ).data;
}

export const activateDepartment = (locale: ApiLocale, id: string) =>
  lifecycle(locale, "activateDepartment", id, adaptDepartment);
export const deactivateDepartment = (locale: ApiLocale, id: string) =>
  lifecycle(locale, "deactivateDepartment", id, adaptDepartment);
export const activateCostCentre = (locale: ApiLocale, id: string) =>
  lifecycle(locale, "activateCostCentre", id, adaptCostCentre);
export const deactivateCostCentre = (locale: ApiLocale, id: string) =>
  lifecycle(locale, "deactivateCostCentre", id, adaptCostCentre);
