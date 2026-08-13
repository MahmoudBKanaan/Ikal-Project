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
}

export const employeeRelationshipContracts = Object.freeze({
  legalEntities: "GET /api/v1/legal-entities",
  brands: "GET /api/v1/brands",
  outlets: "GET /api/v1/outlets",
  outletFormField: false,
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
  });
}
