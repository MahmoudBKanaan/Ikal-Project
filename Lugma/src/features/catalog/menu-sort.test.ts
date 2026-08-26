import { describe, expect, it } from 'vitest';
import type { CatalogItem } from './catalog-api';
import { sortMenuItems } from './menu-sort';

describe('sortMenuItems', () => {
  const items = [
    item('alpha', 12),
    item('beta', 8),
    item('gamma', undefined),
  ];

  it('keeps the published catalog order for most-ordered', () => {
    expect(ids(sortMenuItems(items, 'default'))).toEqual([
      'alpha',
      'beta',
      'gamma',
    ]);
  });

  it('sorts by displayed price and keeps items without a price last', () => {
    const priceById = { alpha: 26, beta: 18 };
    expect(
      ids(sortMenuItems(items, 'price-low', { priceById })),
    ).toEqual(['beta', 'alpha', 'gamma']);
    expect(
      ids(sortMenuItems(items, 'price-high', { priceById })),
    ).toEqual(['alpha', 'beta', 'gamma']);
  });

  it('sorts by public rating average, then review count, and keeps unrated last', () => {
    expect(
      ids(
        sortMenuItems(items, 'rating-high', {
          ratingById: {
            alpha: { average: 4.2, total: 20 },
            beta: { average: 4.8, total: 4 },
            gamma: { average: 0, total: 0 },
          },
        }),
      ),
    ).toEqual(['beta', 'alpha', 'gamma']);
    expect(
      ids(
        sortMenuItems(items, 'rating-high', {
          ratingById: {
            alpha: { average: 4.5, total: 3 },
            beta: { average: 4.5, total: 12 },
          },
        }),
      ),
    ).toEqual(['beta', 'alpha', 'gamma']);
  });

  it('sorts by preparation time and keeps unknown prep last', () => {
    expect(ids(sortMenuItems(items, 'prep-fast'))).toEqual([
      'beta',
      'alpha',
      'gamma',
    ]);
  });

  it('keeps the published catalog order when sort keys match', () => {
    const tied = [item('zeta', 10), item('eta', 10)];
    expect(
      ids(
        sortMenuItems(tied, 'price-low', {
          priceById: { zeta: 20, eta: 20 },
        }),
      ),
    ).toEqual(['zeta', 'eta']);
  });
});

function item(
  id: string,
  estimatedPrepMinutes: number | undefined,
): CatalogItem {
  return {
    item: { id, estimatedPrepMinutes },
    detail: {},
  };
}

function ids(entries: CatalogItem[]): string[] {
  return entries.map((entry) => entry.item.id ?? '');
}
