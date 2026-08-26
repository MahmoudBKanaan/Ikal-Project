import { describe, expect, it } from 'vitest';
import {
  getItemCartCardBottom,
  ITEM_CART_CARD_VIEWPORT_LIFT_RATIO,
} from './item-cart-card-layout';

describe('item cart card layout', () => {
  it('moves the card upward by four percent of the viewport height', () => {
    expect(ITEM_CART_CARD_VIEWPORT_LIFT_RATIO).toBe(0.04);
    expect(getItemCartCardBottom(800)).toBe(80);
  });

  it('keeps the original baseline for an invalid negative height', () => {
    expect(getItemCartCardBottom(-800)).toBe(48);
  });
});
