import { Permission } from "@shared/permissions/permission-catalogue";

export const organizationPermissions = Object.freeze({
  departmentRead: Permission.OrganizationDepartmentRead,
  departmentManage: Permission.OrganizationDepartmentManage,
  costCentreRead: Permission.AccountingCostCenterRead,
  costCentreManage: Permission.AccountingCostCenterManage,
});

export interface OrganizationUnit {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string;
  readonly brandId: string;
  readonly parentId: string | null;
  readonly code: string;
  readonly name: Readonly<{ en: string; ar: string }>;
  readonly status: "ACTIVE" | "INACTIVE";
  readonly kind: "department" | "cost-centre";
}

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "") {
    throw new Error(`Invalid ${field}`);
  }
  return value.trim();
}

function uuid(value: unknown, field: string): string {
  return text(value, field);
}

function optionalUuid(value: unknown, field: string): string | null {
  if (value === null || value === undefined || value === "") return null;
  return uuid(value, field);
}

function status(value: unknown): "ACTIVE" | "INACTIVE" {
  if (value !== "ACTIVE" && value !== "INACTIVE") {
    throw new Error("Invalid status");
  }
  return value;
}

export function adaptDepartment(value: unknown): OrganizationUnit {
  if (!record(value)) throw new Error("Invalid department");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    legalEntityId: uuid(value["legalEntityId"], "legalEntityId"),
    brandId: uuid(value["brandId"], "brandId"),
    parentId: optionalUuid(value["parentId"], "parentId"),
    code: text(value["code"], "code"),
    name: Object.freeze({
      en: text(value["nameEn"], "nameEn"),
      ar: text(value["nameAr"], "nameAr"),
    }),
    status: status(value["status"]),
    kind: "department",
  });
}

export function adaptCostCentre(value: unknown): OrganizationUnit {
  if (!record(value)) throw new Error("Invalid cost centre");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    legalEntityId: uuid(value["legalEntityId"], "legalEntityId"),
    brandId: uuid(value["brandId"], "brandId"),
    parentId: null,
    code: text(value["code"], "code"),
    name: Object.freeze({
      en: text(value["nameEn"], "nameEn"),
      ar: text(value["nameAr"], "nameAr"),
    }),
    status: status(value["status"]),
    kind: "cost-centre",
  });
}

export function adaptOrganizationUnitList(
  value: unknown,
  kind: "department" | "cost-centre",
): readonly OrganizationUnit[] {
  if (!Array.isArray(value)) throw new Error("Invalid organization list");
  return Object.freeze(
    value.map((item) =>
      kind === "department" ? adaptDepartment(item) : adaptCostCentre(item),
    ),
  );
}
