import type { CartLineInput } from '@/features/cart/store';
import type { CatalogItem } from '@/features/catalog/catalog-api';

export interface ConfiguredLinePricing {
  readonly baseUnitPrice: number;
  readonly specificationPriceDelta: number;
  readonly modifierPriceDelta: number;
  readonly unitPrice: number;
}

/**
 * Customer-side estimate for a configured cart line. Checkout remains
 * server-authoritative and revalidates every selected option and delta.
 */
export function configuredLinePricing(
  entry: CatalogItem,
  line: CartLineInput,
  outletId?: string,
): ConfiguredLinePricing | null {
  const activePrices = (entry.detail.prices ?? []).filter(
    (price) => price.status === 'ACTIVE',
  );
  const price = outletId
    ? (activePrices.find((candidate) => candidate.outletId === outletId) ??
      activePrices.find((candidate) => !candidate.outletId))
    : activePrices[0];
  if (!price) return null;
  const selectedOptionIds = new Set(
    line.selections.flatMap((selection) => selection.optionIds),
  );
  const selectedModifierIds = new Set(line.modifierIds ?? []);
  const specificationPriceDelta = (entry.detail.specificationOptions ?? [])
    .filter((option) => option.id && selectedOptionIds.has(option.id))
    .reduce((sum, option) => sum + finiteAmount(option.priceDelta), 0);
  const modifierPriceDelta = (entry.detail.modifiers ?? [])
    .filter((modifier) => modifier.id && selectedModifierIds.has(modifier.id))
    .reduce((sum, modifier) => sum + finiteAmount(modifier.priceDelta), 0);
  const baseUnitPrice = finiteAmount(price.price);
  return {
    baseUnitPrice,
    specificationPriceDelta,
    modifierPriceDelta,
    unitPrice: baseUnitPrice + specificationPriceDelta + modifierPriceDelta,
  };
}

function finiteAmount(value: unknown): number {
  const amount = Number(value ?? 0);
  return Number.isFinite(amount) ? amount : 0;
}
