import type { PublicOffer } from './commerce-api';

/**
 * Returns the authoritative campaign targets while remaining compatible with
 * responses produced before multi-item offers were introduced.
 */
export function offerMenuItemIds(offer: PublicOffer): string[] {
  const targets = (offer.menuItemIds ?? [])
    .map((id) => id.trim())
    .filter(Boolean);
  const uniqueTargets = [...new Set(targets)];
  if (uniqueTargets.length) return uniqueTargets;

  const legacyTarget = offer.menuItemId?.trim();
  return legacyTarget ? [legacyTarget] : [];
}

export function offerTargetsMenuItem(
  offer: PublicOffer,
  menuItemId: string,
): boolean {
  const targets = offerMenuItemIds(offer);
  return targets.length === 0 || targets.includes(menuItemId);
}

export function offerExplicitlyTargetsMenuItem(
  offer: PublicOffer,
  menuItemId: string,
): boolean {
  return offerMenuItemIds(offer).includes(menuItemId);
}

export function singleOfferMenuItemId(offer: PublicOffer): string | undefined {
  const targets = offerMenuItemIds(offer);
  return targets.length === 1 ? targets[0] : undefined;
}
