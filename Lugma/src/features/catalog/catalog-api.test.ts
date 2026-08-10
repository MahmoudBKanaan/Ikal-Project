import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiRequest } from '@/shared/api/http';
import { activePrice, isAvailable, loadCatalog, localizedItemName, type CatalogItem } from './catalog-api';

vi.mock('@/shared/api/http', () => ({ apiRequest: vi.fn() }));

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

  it('selects active outlet pricing and availability without inventing values', () => {
    const entry = { item: { id: 'item', displayNameEn: 'Server meal', displayNameAr: 'وجبة الخادم' }, detail: { prices: [{ outletId: 'a', price: '26', status: 'ACTIVE' }], availability: [{ outletId: 'a', available: false }] } } as CatalogItem;
    expect(localizedItemName(entry.item, 'en')).toBe('Server meal');
    expect(activePrice(entry, 'a')?.price).toBe('26');
    expect(isAvailable(entry, 'a')).toBe(false);
  });
});
