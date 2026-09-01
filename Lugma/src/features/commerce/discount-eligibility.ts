import type { PublicOffer } from './commerce-api';
import { offerMenuItemIds, offerTargetsMenuItem } from './offer-targets';

export interface DiscountableLine {
  menuItemId: string;
  quantity: number;
  unitPrice: number;
}

/**
 * Keeps universal offers and offers targeting at least one item currently in
 * the cart. An empty cart still lists published discounts so a Rewards
 * selection survives until items are added. The backend applies the same
 * item-scope rule; this client-side guard also prevents stale or unscoped
 * responses from exposing an inapplicable offer.
 */
export function applicableDiscounts(
  offers: readonly PublicOffer[],
  cartMenuItemIds: readonly string[],
): PublicOffer[] {
  const cartItems = new Set(cartMenuItemIds);
  return offers.filter(
    (offer) =>
      offer.discountType != null &&
      (cartItems.size === 0 ||
        offerMenuItemIds(offer).length === 0 ||
        offerMenuItemIds(offer).some((id) => cartItems.has(id))),
  );
}

export function meetsOfferMinimum(
  offer: PublicOffer,
  subtotal: number,
): boolean {
  const minimum = Number(offer.minimumSubtotal ?? 0);
  return (
    !Number.isFinite(minimum) || minimum <= 0 || subtotal + 1e-9 >= minimum
  );
}

export function previewOfferDiscount(
  offer: PublicOffer,
  lines: readonly DiscountableLine[],
): number {
  const subtotal = lines.reduce(
    (sum, line) => sum + line.unitPrice * line.quantity,
    0,
  );
  if (!meetsOfferMinimum(offer, subtotal)) return 0;
  const eligible = lines
    .filter((line) => offerTargetsMenuItem(offer, line.menuItemId))
    .reduce((sum, line) => sum + line.unitPrice * line.quantity, 0);
  const value = Number(offer.discountValue);
  if (!Number.isFinite(value) || value <= 0 || eligible <= 0) return 0;
  if (offer.discountType === 'PERCENTAGE') {
    return Math.min(subtotal, (eligible * value) / 100);
  }
  if (offer.discountType === 'FIXED_AMOUNT') {
    return Math.min(eligible, value);
  }
  if (offer.discountType === 'FIXED_ITEM_PRICE') {
    return lines
      .filter((line) => offerTargetsMenuItem(offer, line.menuItemId))
      .reduce((sum, line) => {
        const regular = line.unitPrice * line.quantity;
        const offered = value * line.quantity;
        return sum + Math.max(0, regular - offered);
      }, 0);
  }
  return 0;
}
