import type { CurrentScope } from "./current-scope";

export function scopedQueryKey(
  domain: string,
  operation: string,
  scope: CurrentScope,
  parameters: Readonly<Record<string, unknown>> = {},
): readonly unknown[] {
  return Object.freeze([
    domain,
    operation,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    scope.department?.id ?? null,
    scope.salesChannel?.id ?? null,
    scope.self?.id ?? null,
    Object.freeze({ ...parameters }),
  ]);
}
