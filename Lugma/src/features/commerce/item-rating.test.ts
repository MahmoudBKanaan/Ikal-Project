import { describe, expect, it } from 'vitest';
import { formatItemRatingCard, itemRatingQueryKey } from './item-rating';

describe('formatItemRatingCard', () => {
  it('keeps an em dash when the feed is missing or empty', () => {
    expect(formatItemRatingCard()).toBe('—');
    expect(formatItemRatingCard(null)).toBe('—');
    expect(formatItemRatingCard({ average: 0, total: 0, ratings: [] })).toBe(
      '—',
    );
  });

  it('uses the published average to one decimal place', () => {
    expect(formatItemRatingCard({ average: 4, total: 3 })).toBe('4.0');
    expect(formatItemRatingCard({ average: '4.5', total: 8 })).toBe('4.5');
  });

  it('falls back to the approved review scores when average is absent', () => {
    expect(
      formatItemRatingCard({
        total: 2,
        ratings: [{ rating: 5 }, { rating: 3 }],
      }),
    ).toBe('4.0');
  });
});

describe('itemRatingQueryKey', () => {
  it('matches the public ratings cache used by the reviews screen', () => {
    expect(itemRatingQueryKey('item-1', 'ar')).toEqual([
      'mobile',
      'public',
      'ratings',
      'item-1',
      'ar',
    ]);
    expect(itemRatingQueryKey('item-1')).toEqual([
      'mobile',
      'public',
      'ratings',
      'item-1',
    ]);
  });
});
