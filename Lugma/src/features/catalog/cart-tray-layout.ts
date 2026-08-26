const CART_TRAY_BASE_BOTTOM = 59;

export const CART_TRAY_VIEWPORT_LIFT_RATIO = 0.03;

export function getCartTrayBottom(viewportHeight: number): number {
  return (
    CART_TRAY_BASE_BOTTOM +
    Math.max(0, viewportHeight) * CART_TRAY_VIEWPORT_LIFT_RATIO
  );
}
