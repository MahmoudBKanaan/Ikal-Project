import { describe, expect, it } from 'vitest';
import {
  CART_TRAY_VIEWPORT_LIFT_RATIO,
  getCartTrayBottom,
} from './cart-tray-layout';

describe('cart tray layout', () => {
  it('lifts the cart tray by three percent of the viewport height', () => {
    expect(CART_TRAY_VIEWPORT_LIFT_RATIO).toBe(0.03);
    expect(getCartTrayBottom(800)).toBe(83);
  });

  it('does not move below the original baseline for an invalid height', () => {
    expect(getCartTrayBottom(-800)).toBe(59);
  });
});
