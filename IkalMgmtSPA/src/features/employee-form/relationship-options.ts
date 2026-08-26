import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export interface EmployeeRelationshipOption {
  readonly id: string;
  readonly labelAr: string;
  readonly labelEn: string;
  readonly active: boolean;
  readonly parentId: string | null;
}

export interface EmployeeRelationshipOptions {
  readonly legalEntities: readonly EmployeeRelationshipOption[];
  readonly brands: readonly EmployeeRelationshipOption[];
  readonly outlets: readonly EmployeeRelationshipOption[];
  readonly departments: readonly EmployeeRelationshipOption[];
  readonly costCentres: readonly EmployeeRelationshipOption[];
  readonly roles?: readonly EmployeeRelationshipOption[];
  readonly accessScopes?: readonly EmployeeRelationshipOption[];
}

export const employeeRelationshipContracts = Object.freeze({
  legalEntities: generatedOperationDescriptor("searchLegalEntities"),
  brands: generatedOperationDescriptor("searchBrands"),
  outlets: generatedOperationDescriptor("searchOutlets"),
  departments: generatedOperationDescriptor("getDepartments"),
  costCentres: generatedOperationDescriptor("getCostCentres"),
  roles: generatedOperationDescriptor("getRoles"),
  accessScopes: generatedOperationDescriptor("listAccessScopes"),
  outletFormField: true,
  source: "server-only",
  backendValidationFinal: true,
});

export function employeeRelationshipQueryKey(scope: CurrentScope) {
  return [
    "hr",
    "employee-form-relationships",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export function enabledEmployeeRelationshipOptions(
  options: EmployeeRelationshipOptions,
): EmployeeRelationshipOptions {
  return Object.freeze({
    legalEntities: Object.freeze(
      options.legalEntities.filter((option) => option.active),
    ),
    brands: Object.freeze(options.brands.filter((option) => option.active)),
    outlets: Object.freeze(options.outlets.filter((option) => option.active)),
    departments: Object.freeze(
      options.departments.filter((option) => option.active),
    ),
    costCentres: Object.freeze(
      options.costCentres.filter((option) => option.active),
    ),
    roles: Object.freeze(
      (options.roles ?? []).filter((option) => option.active),
    ),
    accessScopes: Object.freeze(
      (options.accessScopes ?? []).filter((option) => option.active),
    ),
  });
}
