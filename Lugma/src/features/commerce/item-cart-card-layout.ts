const ITEM_CART_CARD_BASE_BOTTOM = 48;

export const ITEM_CART_CARD_VIEWPORT_LIFT_RATIO = 0.04;

export function getItemCartCardBottom(viewportHeight: number): number {
  return (
    ITEM_CART_CARD_BASE_BOTTOM +
    Math.max(0, viewportHeight) * ITEM_CART_CARD_VIEWPORT_LIFT_RATIO
  );
}
