import { describe, expect, it } from 'vitest';
import type { PublicOffer } from './commerce-api';
import { calculateItemOfferPrice, selectItemOffer } from './item-offers';

const offer = (overrides: Partial<PublicOffer>): PublicOffer => ({
  id: 'offer',
  code: 'ITEM_OFFER',
  menuItemId: 'item',
  discountType: 'FIXED_ITEM_PRICE',
  discountValue: 21,
  startsAt: '2026-01-01T00:00:00Z',
  ...overrides,
});

describe('item offer pricing', () => {
  it('calculates backend-supported item discount types', () => {
    expect(calculateItemOfferPrice(offer({}), 26)).toBe(21);
    expect(
      calculateItemOfferPrice(
        offer({ discountType: 'PERCENTAGE', discountValue: 25 }),
        20,
      ),
    ).toBe(15);
    expect(
      calculateItemOfferPrice(
        offer({ discountType: 'FIXED_AMOUNT', discountValue: 4 }),
        20,
      ),
    ).toBe(16);
  });

  it('selects only a real discount linked to the requested item', () => {
    expect(
      selectItemOffer(
        [offer({}), offer({ id: 'other', menuItemId: 'other-item' })],
        'item',
        26,
      )?.offerPrice,
    ).toBe(21);
    expect(selectItemOffer([offer({})], 'other-item', 26)).toBeUndefined();
    expect(
      selectItemOffer([offer({ menuItemId: null })], 'item', 26),
    ).toBeUndefined();
  });

  it('applies one multi-item campaign to every selected menu item', () => {
    const campaign = offer({
      menuItemId: 'wrap',
      menuItemIds: ['wrap', 'drink'],
    });

    expect(selectItemOffer([campaign], 'wrap', 26)?.offer.id).toBe('offer');
    expect(selectItemOffer([campaign], 'drink', 26)?.offer.id).toBe('offer');
    expect(selectItemOffer([campaign], 'dessert', 26)).toBeUndefined();
  });
});
