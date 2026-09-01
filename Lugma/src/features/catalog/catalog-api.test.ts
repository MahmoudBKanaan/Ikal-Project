import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiRequest } from '@/shared/api/http';
import {
  activePrice,
  cartOutletId,
  catalogImageCacheKey,
  isAvailable,
  loadCatalog,
  loadHeroImages,
  localizedItemName,
  matchesLocalizedItemSearch,
  menuItemImageUri,
  rewriteCatalogImagePath,
  stableFallbackSlot,
  type CatalogItem,
} from './catalog-api';

vi.mock('@/shared/api/http', () => ({ apiRequest: vi.fn() }));
vi.mock('@/shared/config/runtime', () => ({
  runtime: {
    apiUrl: 'http://127.0.0.1:8080',
    brandCode: 'LUQMA',
    salesChannelCode: 'IKAL_APP',
  },
}));

describe('catalog backend adapter', () => {
  beforeEach(() => vi.mocked(apiRequest).mockReset());

  it('sorts hero slides and removes repeated physical image sources', async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({
      success: true,
      data: [
        {
          id: 'third',
          imageUrl: '/heroes/02.webp',
          altText: 'Third',
          sortOrder: 2,
          pixelWidth: 1280,
          pixelHeight: 592,
        },
        {
          id: 'first',
          imageUrl: '/heroes/01.webp',
          altText: 'First',
          sortOrder: 0,
          pixelWidth: 1280,
          pixelHeight: 592,
        },
        {
          id: 'duplicate',
          imageUrl: '/HEROES/01.webp',
          altText: 'Duplicate',
          sortOrder: 1,
          pixelWidth: 1280,
          pixelHeight: 592,
        },
      ],
    });

    const result = await loadHeroImages();

    expect(result.map((image) => image.id)).toEqual(['first', 'third']);
    expect(apiRequest).toHaveBeenCalledWith(
      '/api/v1/public/brands/LUQMA/hero-images',
    );
  });

  it('loads the menu, item details, and server-derived outlet IDs', async () => {
    vi.mocked(apiRequest)
      .mockResolvedValueOnce({
        success: true,
        data: {
          categories: [{ id: 'cat', nameEn: 'Meals' }],
          items: [{ id: 'item', displayNameEn: 'Meal' }],
        },
      })
      .mockResolvedValueOnce({
        success: true,
        data: {
          prices: [
            {
              outletId: 'outlet',
              price: '26.0000',
              currency: 'SAR',
              status: 'ACTIVE',
            },
          ],
        },
      });
    const result = await loadCatalog();
    expect(result.outletIds).toEqual(['outlet']);
    expect(result.items).toHaveLength(1);
    expect(apiRequest).toHaveBeenNthCalledWith(
      1,
      '/api/v1/public/brands/LUQMA/menu?salesChannelCode=IKAL_APP',
    );
    expect(apiRequest).toHaveBeenNthCalledWith(
      2,
      '/api/v1/public/menu-items/item?salesChannelCode=IKAL_APP',
    );
  });

  it('uses embedded catalog details without issuing per-item requests', async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({
      success: true,
      data: {
        categories: [{ id: 'cat', nameEn: 'Meals' }],
        items: [{ id: 'item', displayNameEn: 'Meal' }],
        itemDetails: [
          {
            item: { id: 'item', displayNameEn: 'Meal' },
            prices: [
              {
                outletId: 'outlet',
                price: '26.0000',
                currency: 'SAR',
                status: 'ACTIVE',
              },
            ],
          },
        ],
      },
    });

    const result = await loadCatalog();

    expect(result.outletIds).toEqual(['outlet']);
    expect(result.items[0]?.detail.prices?.[0]?.price).toBe('26.0000');
    expect(apiRequest).toHaveBeenCalledTimes(1);
  });

  it('selects active outlet pricing and availability without inventing values', () => {
    const entry = {
      item: {
        id: 'item',
        displayNameEn: 'Server meal',
        displayNameAr: 'وجبة الخادم',
      },
      detail: {
        prices: [{ outletId: 'a', price: '26', status: 'ACTIVE' }],
        availability: [{ outletId: 'a', available: false }],
      },
    } as CatalogItem;
    expect(localizedItemName(entry.item, 'en')).toBe('Server meal');
    expect(activePrice(entry, 'a')?.price).toBe('26');
    expect(isAvailable(entry, 'a')).toBe(false);
  });

  it('applies a global price to the selected cart outlet', () => {
    const entry = {
      item: { id: 'new-item' },
      detail: {
        prices: [{ price: '5', status: 'ACTIVE' }],
        availability: [{ outletId: 'luqma-outlet', available: true }],
      },
    } as CatalogItem;

    expect(activePrice(entry, 'luqma-outlet')?.price).toBe('5');
    expect(cartOutletId(entry, 'luqma-outlet')).toBe('luqma-outlet');
    expect(cartOutletId(entry)).toBe('luqma-outlet');
  });

  it('does not borrow a price belonging to another selected outlet', () => {
    const entry = {
      item: { id: 'outlet-specific-item' },
      detail: {
        prices: [{ outletId: 'other-outlet', price: '10', status: 'ACTIVE' }],
      },
    } as CatalogItem;

    expect(activePrice(entry, 'luqma-outlet')).toBeUndefined();
    expect(isAvailable(entry, 'luqma-outlet')).toBe(false);
  });

  it('selects the requested sales-channel price independently of backend ordering', () => {
    const entry = {
      item: { id: 'multi-channel-item' },
      detail: {
        prices: [
          {
            outletId: 'outlet',
            salesChannelId: 'in-branch',
            price: '18',
            status: 'ACTIVE',
          },
          {
            outletId: 'outlet',
            salesChannelId: 'ikal-app',
            price: '20',
            status: 'ACTIVE',
          },
        ],
      },
    } as CatalogItem;

    expect(activePrice(entry, 'outlet', 'ikal-app')?.price).toBe('20');
    expect(activePrice(entry, 'outlet', 'in-branch')?.price).toBe('18');
  });

  it('searches only localized item fields for the active language', () => {
    const entry = {
      item: {
        id: 'item',
        displayNameEn: 'Grilled chicken',
        displayNameAr: 'دَجَاج مشوي',
        descriptionEn: 'Served fresh',
        descriptionAr: 'يقدم طازجاً',
      },
      detail: {},
    } as CatalogItem;

    expect(matchesLocalizedItemSearch(entry, 'grilled', 'en')).toBe(true);
    expect(matchesLocalizedItemSearch(entry, 'دجاج', 'en')).toBe(false);
    expect(matchesLocalizedItemSearch(entry, 'دجاج', 'ar')).toBe(true);
    expect(matchesLocalizedItemSearch(entry, 'fresh', 'ar')).toBe(false);
  });

  it('resolves backend-owned catalog image paths and preserves absolute URLs', () => {
    expect(
      menuItemImageUri({ imageFileId: '/catalog/luqma/images/01.webp' }),
    ).toBe('http://127.0.0.1:8080/catalog/v1/luqma/images/01.webp');
    expect(
      menuItemImageUri({ imageFileId: '/catalog/v1/luqma/images/01.webp' }),
    ).toBe('http://127.0.0.1:8080/catalog/v1/luqma/images/01.webp');
    expect(
      menuItemImageUri(
        { imageFileId: '/catalog/v1/luqma/images/01.webp' },
        320,
      ),
    ).toBe('http://127.0.0.1:8080/catalog/v1/luqma/thumbs/320/01.webp');
    expect(
      menuItemImageUri(
        { imageFileId: '/catalog/v1/luqma/images/01.webp' },
        640,
      ),
    ).toBe('http://127.0.0.1:8080/catalog/v1/luqma/thumbs/640/01.webp');
    expect(
      menuItemImageUri({ imageFileId: 'https://cdn.example.test/item.webp' }),
    ).toBe('https://cdn.example.test/item.webp');
    expect(menuItemImageUri({ imageFileId: 'legacy-file-id' })).toBeNull();
  });

  it('prefers versioned uploaded-image URLs for every catalog image size', () => {
    const item = {
      id: 'item-a',
      imageFileId: '067b3f51-947c-4c48-8e83-4c9ccfc0893c',
      imageUrl:
        '/api/v1/public/menu-items/item-a/image?v=067b3f51-947c-4c48-8e83-4c9ccfc0893c',
    };
    const expected =
      'http://127.0.0.1:8080/api/v1/public/menu-items/item-a/image?v=067b3f51-947c-4c48-8e83-4c9ccfc0893c';

    expect(menuItemImageUri(item, 'original')).toBe(expected);
    expect(menuItemImageUri(item, 320)).toBe(expected);
    expect(menuItemImageUri(item, 640)).toBe(expected);
    expect(
      catalogImageCacheKey(item.id, 640, menuItemImageUri(item, 640)),
    ).not.toBe(
      catalogImageCacheKey(
        item.id,
        640,
        expected.replace('067b3f51', '167b3f51'),
      ),
    );
  });

  it('does not invent thumbnails for non-catalog paths or mix item cache identities', () => {
    expect(
      rewriteCatalogImagePath('/catalog/v1/luqma/heroes/01.webp', 320),
    ).toBeNull();
    expect(
      rewriteCatalogImagePath('/catalog/v1/luqma/thumbs/320/01.webp', 640),
    ).toBe('/catalog/v1/luqma/thumbs/640/01.webp');
    expect(
      rewriteCatalogImagePath(
        '/catalog/v1/luqma/thumbs/640/01.webp',
        'original',
      ),
    ).toBe('/catalog/v1/luqma/images/01.webp');
    expect(
      menuItemImageUri({ imageFileId: '/api/v1/public/files/abc.webp' }, 320),
    ).toBeNull();
    expect(
      catalogImageCacheKey(
        'item-a',
        320,
        'http://127.0.0.1:8080/catalog/v1/luqma/thumbs/320/01.webp',
      ),
    ).not.toBe(
      catalogImageCacheKey(
        'item-b',
        320,
        'http://127.0.0.1:8080/catalog/v1/luqma/thumbs/320/01.webp',
      ),
    );
    expect(
      catalogImageCacheKey(
        'item-a',
        320,
        'http://127.0.0.1:8080/catalog/v1/luqma/thumbs/320/01.webp',
      ),
    ).not.toBe(
      catalogImageCacheKey(
        'item-a',
        'original',
        'http://127.0.0.1:8080/catalog/v1/luqma/images/01.webp',
      ),
    );
    expect(stableFallbackSlot('item-a', 0, 4)).toBe(
      stableFallbackSlot('item-a', 9, 4),
    );
    expect(stableFallbackSlot('item-a', 0, 4)).not.toBe(
      stableFallbackSlot('item-b', 0, 4),
    );
  });
});
