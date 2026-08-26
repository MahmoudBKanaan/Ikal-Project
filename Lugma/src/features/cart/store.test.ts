import { describe, expect, it } from 'vitest';
import {
  indexCartQuantities,
  normalizeCartLines,
  upsertCartLine,
} from './store';

describe('cart quantity index', () => {
  it('indexes canonical catalog lines by menu item id', () => {
    expect(
      indexCartQuantities([
        { key: 'catalog:item', menuItemId: 'item', quantity: 2, selections: [] },
        { key: 'configured:item', menuItemId: 'item', quantity: 3, selections: [] },
        { key: 'catalog:other', menuItemId: 'other', quantity: 1, selections: [] },
      ]),
    ).toEqual({ item: 2, other: 1 });
  });

  it('updates an existing configured line instead of duplicating it', () => {
    const existing = {
      key: 'catalog:item:white',
      menuItemId: 'item',
      quantity: 1,
      selections: [{ specificationId: 'bread', optionIds: ['white'] }],
    };
    const updated = { ...existing, quantity: 3 };

    expect(upsertCartLine([existing, existing], updated)).toEqual([updated]);
    expect(normalizeCartLines([existing, updated])).toEqual([updated]);
  });

});
