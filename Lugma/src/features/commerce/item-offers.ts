import type { PublicOffer } from './commerce-api';
import { offerExplicitlyTargetsMenuItem } from './offer-targets';

export interface ItemOfferPricing {
  offer: PublicOffer;
  regularPrice: number;
  offerPrice: number;
}

export function calculateItemOfferPrice(
  offer: PublicOffer,
  regularPrice: number,
): number | null {
  const value = Number(offer.discountValue);
  if (
    !Number.isFinite(regularPrice) ||
    regularPrice < 0 ||
    !Number.isFinite(value)
  )
    return null;
  if (offer.discountType === 'FIXED_ITEM_PRICE') return Math.max(0, value);
  if (offer.discountType === 'PERCENTAGE')
    return Math.max(0, regularPrice * (1 - value / 100));
  if (offer.discountType === 'FIXED_AMOUNT')
    return Math.max(0, regularPrice - value);
  return null;
}

export function selectItemOffer(
  offers: readonly PublicOffer[],
  menuItemId: string,
  regularPrice: number,
): ItemOfferPricing | undefined {
  return offers
    .filter((offer) => offerExplicitlyTargetsMenuItem(offer, menuItemId))
    .map((offer) => ({
      offer,
      regularPrice,
      offerPrice: calculateItemOfferPrice(offer, regularPrice),
    }))
    .filter(
      (value): value is ItemOfferPricing =>
        value.offerPrice != null && value.offerPrice < regularPrice,
    )
    .sort(
      (left, right) =>
        left.offerPrice - right.offerPrice ||
        left.offer.code.localeCompare(right.offer.code),
    )[0];
}
