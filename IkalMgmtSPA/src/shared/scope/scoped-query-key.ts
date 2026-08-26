import type { CurrentScope } from "./current-scope";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  createScopedQueryKeyFactory,
  type QueryFilters,
} from "@shared/api/query-key-factory";

export function scopedQueryKey(
  domain: string,
  operation: string,
  scope: CurrentScope,
  parameters: QueryFilters = {},
  locale: ApiLocale = "en",
  resourceId: string | null = null,
): readonly unknown[] {
  return createScopedQueryKeyFactory(domain, operation)(scope, {
    locale,
    resourceId,
    filters: parameters,
  });
}
