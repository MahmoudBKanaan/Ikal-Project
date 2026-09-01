import {
  inferCatalogSalesChannelId,
  resolveCheckoutPriceScope,
} from './checkout-price-scope';
import { describe, expect, it } from 'vitest';

const outletId = 'outlet';
const channelId = 'ikal-app';
const catalog = [
  {
    detail: {
      prices: [
        {
          outletId,
          salesChannelId: channelId,
          status: 'ACTIVE',
        },
      ],
    },
  },
];

describe('checkout price scope', () => {
  it('uses the selected outlet and catalog channel for a global price', () => {
    expect(
      resolveCheckoutPriceScope(catalog, { status: 'ACTIVE' }, outletId),
    ).toEqual({ outletId, salesChannelId: channelId });
  });

  it('preserves an explicitly scoped price', () => {
    expect(
      resolveCheckoutPriceScope(
        catalog,
        { outletId: 'specific-outlet', salesChannelId: 'specific-channel' },
        outletId,
      ),
    ).toEqual({
      outletId: 'specific-outlet',
      salesChannelId: 'specific-channel',
    });
  });

  it('does not guess when the catalog publishes multiple active channels', () => {
    expect(
      inferCatalogSalesChannelId(
        [
          ...catalog,
          {
            detail: {
              prices: [
                {
                  outletId,
                  salesChannelId: 'other-channel',
                  status: 'ACTIVE',
                },
              ],
            },
          },
        ],
        outletId,
      ),
    ).toBeUndefined();
  });

  it('uses the backend-resolved channel for a multi-channel catalog', () => {
    const multiChannelCatalog = [
      ...catalog,
      {
        detail: {
          prices: [
            {
              outletId,
              salesChannelId: 'other-channel',
              status: 'ACTIVE',
            },
          ],
        },
      },
    ];

    expect(
      resolveCheckoutPriceScope(
        multiChannelCatalog,
        { outletId, salesChannelId: channelId, status: 'ACTIVE' },
        outletId,
        channelId,
      ),
    ).toEqual({ outletId, salesChannelId: channelId });
  });

  it('rejects a price from a different channel than the backend-resolved scope', () => {
    expect(
      resolveCheckoutPriceScope(
        catalog,
        { outletId, salesChannelId: 'other-channel', status: 'ACTIVE' },
        outletId,
        channelId,
      ),
    ).toBeNull();
  });
});
