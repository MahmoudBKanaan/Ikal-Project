import { describe, expect, it } from 'vitest';
import { orderHistoryCatalogItem } from './order-history-image';

describe('orderHistoryCatalogItem', () => {
  it('prefers the live catalog item so the card uses the same image as the menu', () => {
    expect(
      orderHistoryCatalogItem(
        {
          firstItemMenuItemId: 'item-1',
          firstItemImageFileId: '/catalog/luqma/images/stale.webp',
        },
        [
          {
            item: {
              id: 'item-1',
              imageFileId: '/catalog/v1/luqma/images/06.webp',
            },
            detail: {},
          },
        ],
      ),
    ).toMatchObject({
      id: 'item-1',
      imageFileId: '/catalog/v1/luqma/images/06.webp',
    });
  });

  it('falls back to the order projection when the catalog has not loaded the item', () => {
    expect(
      orderHistoryCatalogItem(
        {
          firstItemMenuItemId: 'item-1',
          firstItemImageFileId: '/catalog/luqma/images/06.webp',
        },
        [],
      ),
    ).toEqual({
      id: 'item-1',
      imageFileId: '/catalog/luqma/images/06.webp',
    });
  });

  it('returns null when the order has no first item', () => {
    expect(
      orderHistoryCatalogItem({ firstItemMenuItemId: null }, undefined),
    ).toBeNull();
  });
});
