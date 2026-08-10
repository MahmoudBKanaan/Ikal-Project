import { describe, expect, it } from 'vitest';
import { cartKey, quantityFor } from './cart-actions';

describe('catalog cart actions', () => {
  it('uses deterministic item keys and reads draft quantities', () => {
    expect(cartKey('item')).toBe('catalog:item');
    expect(quantityFor([{ key: 'catalog:item', menuItemId: 'item', quantity: 2, selections: [] }], 'item')).toBe(2);
    expect(quantityFor([], 'item')).toBe(0);
  });
});
