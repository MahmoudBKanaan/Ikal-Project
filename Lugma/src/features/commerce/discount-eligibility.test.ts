import { describe, expect, it } from 'vitest';
import type { PublicOffer } from './commerce-api';
import {
  applicableDiscounts,
  meetsOfferMinimum,
  previewOfferDiscount,
} from './discount-eligibility';

const offer = (
  id: string,
  menuItemId?: string | null,
  extras: Partial<PublicOffer> = {},
): PublicOffer => ({
  id,
  code: id,
  titleEn: id,
  discountType: 'PERCENTAGE',
  discountValue: '10.0000',
  menuItemId,
  startsAt: '2026-01-01T00:00:00Z',
  ...extras,
});

describe('applicableDiscounts', () => {
  it('keeps universal and matching item discounts and removes all others', () => {
    expect(
      applicableDiscounts(
        [
          offer('universal', null),
          offer('wrap-only', 'wrap'),
          offer('meal-only', 'meal'),
        ],
        ['wrap', 'drink'],
      ).map((value) => value.id),
    ).toEqual(['universal', 'wrap-only']);
  });

  it('keeps published discounts visible when the cart is empty', () => {
    expect(
      applicableDiscounts(
        [offer('universal', null), offer('wrap-only', 'wrap')],
        [],
      ).map((value) => value.id),
    ).toEqual(['universal', 'wrap-only']);
  });

  it('keeps a multi-item campaign when any selected target is in the cart', () => {
    const campaign = offer('meal-deal', 'wrap', {
      menuItemIds: ['wrap', 'drink'],
    });

    expect(applicableDiscounts([campaign], ['drink'])).toEqual([campaign]);
    expect(applicableDiscounts([campaign], ['dessert'])).toEqual([]);
  });
});

describe('previewOfferDiscount', () => {
  const lines = [
    { menuItemId: 'wrap', quantity: 2, unitPrice: 26 },
    { menuItemId: 'drink', quantity: 1, unitPrice: 10 },
  ];

  it('mirrors backend percentage, fixed-amount, and fixed-item-price math', () => {
    expect(previewOfferDiscount(offer('ten'), lines)).toBe(6.2);
    expect(
      previewOfferDiscount(
        offer('five', 'wrap', {
          discountType: 'FIXED_AMOUNT',
          discountValue: '5',
        }),
        lines,
      ),
    ).toBe(5);
    expect(
      previewOfferDiscount(
        offer('wrap-21', 'wrap', {
          discountType: 'FIXED_ITEM_PRICE',
          discountValue: '21',
        }),
        lines,
      ),
    ).toBe(10);
  });

  it('returns zero when the cart is below the offer minimum', () => {
    expect(
      meetsOfferMinimum(offer('meal', null, { minimumSubtotal: '28' }), 26),
    ).toBe(false);
    expect(
      previewOfferDiscount(offer('meal', null, { minimumSubtotal: '28' }), [
        { menuItemId: 'wrap', quantity: 1, unitPrice: 26 },
      ]),
    ).toBe(0);
  });

  it('previews a multi-item campaign across every selected target', () => {
    expect(
      previewOfferDiscount(
        offer('meal-deal', 'wrap', {
          menuItemIds: ['wrap', 'drink'],
          discountType: 'PERCENTAGE',
          discountValue: '10',
        }),
        lines,
      ),
    ).toBe(6.2);
  });
});
