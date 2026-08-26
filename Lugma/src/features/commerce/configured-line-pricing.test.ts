import { describe, expect, it } from 'vitest';
import type { CartLineInput } from '@/features/cart/store';
import type { CatalogItem } from '@/features/catalog/catalog-api';
import { configuredLinePricing } from './configured-line-pricing';

describe('configured cart-line pricing', () => {
  it('adds selected specification and modifier deltas to the base price', () => {
    const line: CartLineInput = {
      key: 'catalog:item:large,cheese',
      menuItemId: 'item',
      quantity: 2,
      selections: [{ specificationId: 'size', optionIds: ['large'] }],
      modifierIds: ['cheese'],
    };
    const entry = {
      item: { id: 'item' },
      detail: {
        prices: [
          {
            price: '15.0000',
            outletId: 'outlet',
            status: 'ACTIVE',
          },
        ],
        specificationOptions: [
          { id: 'large', specificationId: 'size', priceDelta: 2 },
          { id: 'medium', specificationId: 'size', priceDelta: 0 },
        ],
        modifiers: [{ id: 'cheese', priceDelta: 1.5 }],
      },
    } as CatalogItem;

    expect(configuredLinePricing(entry, line, 'outlet')).toEqual({
      baseUnitPrice: 15,
      specificationPriceDelta: 2,
      modifierPriceDelta: 1.5,
      unitPrice: 18.5,
    });
  });
});
