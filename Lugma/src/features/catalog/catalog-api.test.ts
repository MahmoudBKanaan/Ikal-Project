import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiRequest } from '@/shared/api/http';
import { activePrice, isAvailable, loadCatalog, localizedItemName, menuItemImageUri, type CatalogItem } from './catalog-api';

vi.mock('@/shared/api/http', () => ({ apiRequest: vi.fn() }));
vi.mock('@/shared/config/runtime', () => ({ runtime: { apiUrl: 'http://127.0.0.1:8080' } }));

describe('catalog backend adapter', () => {
  beforeEach(() => vi.mocked(apiRequest).mockReset());

  it('loads the menu, item details, and server-derived outlet IDs', async () => {
    vi.mocked(apiRequest)
      .mockResolvedValueOnce({ success: true, data: { categories: [{ id: 'cat', nameEn: 'Meals' }], items: [{ id: 'item', displayNameEn: 'Meal' }] } })
      .mockResolvedValueOnce({ success: true, data: { prices: [{ outletId: 'outlet', price: '26.0000', currency: 'SAR', status: 'ACTIVE' }] } });
    const result = await loadCatalog();
    expect(result.outletIds).toEqual(['outlet']);
    expect(result.items).toHaveLength(1);
    expect(apiRequest).toHaveBeenNthCalledWith(1, '/api/v1/public/brands/LUQMA/menu');
    expect(apiRequest).toHaveBeenNthCalledWith(2, '/api/v1/public/menu-items/item');
  });

  it('uses embedded catalog details without issuing per-item requests', async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({
      success: true,
      data: {
        categories: [{ id: 'cat', nameEn: 'Meals' }],
        items: [{ id: 'item', displayNameEn: 'Meal' }],
        itemDetails: [{
          item: { id: 'item', displayNameEn: 'Meal' },
          prices: [{ outletId: 'outlet', price: '26.0000', currency: 'SAR', status: 'ACTIVE' }],
        }],
      },
    });

    const result = await loadCatalog();

    expect(result.outletIds).toEqual(['outlet']);
    expect(result.items[0]?.detail.prices?.[0]?.price).toBe('26.0000');
    expect(apiRequest).toHaveBeenCalledTimes(1);
  });

  it('selects active outlet pricing and availability without inventing values', () => {
    const entry = { item: { id: 'item', displayNameEn: 'Server meal', displayNameAr: 'وجبة الخادم' }, detail: { prices: [{ outletId: 'a', price: '26', status: 'ACTIVE' }], availability: [{ outletId: 'a', available: false }] } } as CatalogItem;
    expect(localizedItemName(entry.item, 'en')).toBe('Server meal');
    expect(activePrice(entry, 'a')?.price).toBe('26');
    expect(isAvailable(entry, 'a')).toBe(false);
  });

  it('resolves backend-owned catalog image paths and preserves absolute URLs', () => {
    expect(menuItemImageUri({ imageFileId: '/catalog/luqma/images/01.webp' }))
      .toBe('http://127.0.0.1:8080/catalog/luqma/images/01.webp');
    expect(menuItemImageUri({ imageFileId: 'https://cdn.example.test/item.webp' }))
      .toBe('https://cdn.example.test/item.webp');
    expect(menuItemImageUri({ imageFileId: 'legacy-file-id' })).toBeNull();
  });
});
