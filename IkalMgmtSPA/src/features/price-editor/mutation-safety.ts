import type { QueryClient } from "@tanstack/react-query";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { priceEditorQueryKey } from "./model";

export interface PriceChangeSummary {
  readonly itemLabel: string;
  readonly outletLabel: string;
  readonly salesChannelLabel: string;
  readonly exactAmount: string;
  readonly currency: string;
  readonly taxIncluded: boolean;
  readonly validFrom: string;
  readonly validTo: string | null;
}

export function requirePriceChangeConfirmation(
  summary: PriceChangeSummary,
  confirmChange: (summary: PriceChangeSummary) => boolean | Promise<boolean>,
): boolean | Promise<boolean> {
  return confirmChange(Object.freeze({ ...summary }));
}

export function affectedPriceQueryKeys(scope: CurrentScope, itemId: string) {
  const dimensions = [
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
  return Object.freeze([
    priceEditorQueryKey(scope, itemId),
    ["menu", "item-editor", ...dimensions, itemId] as const,
    ["menu", "list", ...dimensions] as const,
    ["menu", "detail", ...dimensions] as const,
    ["public-preview", "menu-item", ...dimensions, itemId] as const,
  ]);
}

export async function invalidateAfterPriceMutation(
  client: Pick<QueryClient, "invalidateQueries">,
  scope: CurrentScope,
  itemId: string,
): Promise<void> {
  for (const queryKey of affectedPriceQueryKeys(scope, itemId)) {
    await client.invalidateQueries({ queryKey, refetchType: "active" });
  }
}
