import type { ApiLocale } from "./contracts/api-response";
import type { CurrentScope } from "@shared/scope/current-scope";

export type QueryFilterValue =
  string | number | boolean | null | readonly string[];

export type QueryFilters = Readonly<Record<string, QueryFilterValue>>;

export interface QueryKeyInput<TFilters extends QueryFilters> {
  readonly locale: ApiLocale;
  readonly filters: TFilters;
  readonly resourceId: string | null;
}

function scopeIds(scope: CurrentScope) {
  return Object.freeze({
    companyId: scope.company?.id ?? null,
    legalEntityId: scope.legalEntity?.id ?? null,
    brandId: scope.brand?.id ?? null,
    outletId: scope.outlet?.id ?? null,
    kitchenId: scope.kitchen?.id ?? null,
    departmentId: scope.department?.id ?? null,
    salesChannelId: scope.salesChannel?.id ?? null,
    selfId: scope.self?.id ?? null,
  });
}

function canonicalFilters<TFilters extends QueryFilters>(
  filters: TFilters,
): TFilters {
  return Object.freeze(
    Object.fromEntries(
      Object.entries(filters)
        .sort(([left], [right]) => left.localeCompare(right))
        .map(([key, value]) => [key, freezeFilterValue(value)]),
    ),
  ) as TFilters;
}

function freezeFilterValue(value: QueryFilterValue): QueryFilterValue {
  return isStringArray(value)
    ? Object.freeze(value.map((item) => item))
    : value;
}

function isStringArray(value: QueryFilterValue): value is readonly string[] {
  return Array.isArray(value);
}

/** Creates a domain-owned, typed cache-key constructor. */
export function createScopedQueryKeyFactory<
  const TDomain extends string,
  const TOperation extends string,
>(domain: TDomain, operation: TOperation) {
  return <TFilters extends QueryFilters>(
    scope: CurrentScope,
    input: QueryKeyInput<TFilters>,
  ) =>
    Object.freeze([
      domain,
      operation,
      scopeIds(scope),
      input.locale,
      input.resourceId,
      canonicalFilters(input.filters),
    ] as const);
}
