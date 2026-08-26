import {
  BRAND_DETAIL_FORBIDDEN_SIGNAL_PATTERN,
  buildBrandDetailProjection,
  buildMenuPreview,
} from './brand-detail-model';
import { parsePublicMenuCatalog } from './public-menu-model';

import type {
  PublicBrandResponse,
  PublicMenuCatalogResponse,
} from '@shared/api/generated/types.gen';

const brand: PublicBrandResponse = {
  brandCode: 'shhala',
  displayName: "SH'Hala",
  brandType: 'DRIVE_THROUGH_CAFE',
  positioning: 'CORE',
  displayDescription: 'Drive-through cafe for everyday moments.',
};

const catalog: PublicMenuCatalogResponse = {
  categories: [
    { id: 'c1', displayName: 'Drinks', sortOrder: 1 },
    { id: 'c2', displayName: 'Snacks', sortOrder: 2 },
  ],
  items: [
    {
      id: 'i1',
      menuCategoryId: 'c1',
      displayName: 'Saudi coffee',
      displayDescription: 'Light roast',
    },
    {
      id: 'i2',
      menuCategoryId: 'c2',
      displayName: 'Sambosa',
    },
  ],
};

describe('brand detail model (P-009–P-012)', () => {
  it('P-010: builds identity, story, destinations, and menu preview from backend data', () => {
    const projection = buildBrandDetailProjection(brand, catalog);
    expect(projection).toMatchObject({
      brandCode: 'shhala',
      displayName: "SH'Hala",
      story: 'Drive-through cafe for everyday moments.',
      hasLocationHours: false,
      hasOpenStatus: false,
      hasCommercialSignals: false,
    });
    expect(projection?.menuPreview).toHaveLength(2);
    expect(projection?.menuPreview[0]).toMatchObject({
      name: 'Saudi coffee',
      categoryLabel: 'Drinks',
    });
  });

  it('P-011/P-012: never enables location/hours or commercial signals', () => {
    const projection = buildBrandDetailProjection(brand, catalog);
    expect(projection?.hasLocationHours).toBe(false);
    expect(projection?.hasOpenStatus).toBe(false);
    expect(projection?.hasCommercialSignals).toBe(false);
    const serialized = JSON.stringify(projection);
    expect(serialized).not.toMatch(BRAND_DETAIL_FORBIDDEN_SIGNAL_PATTERN);
    expect(serialized).not.toMatch(/price|sar|offer|rating|open now/i);
  });

  it('keeps the complete backend-provided menu', () => {
    const many: PublicMenuCatalogResponse = {
      items: Array.from({ length: 12 }, (_, index) => ({
        id: `item-${String(index)}`,
        displayName: `Item ${String(index)}`,
      })),
    };
    expect(buildMenuPreview(many)).toHaveLength(12);
  });

  it('uses the backend public image URL instead of treating a file UUID as a path', () => {
    const uploaded = parsePublicMenuCatalog({
      items: [
        {
          id: 'item-id',
          displayName: 'Uploaded item',
          imageFileId: '36e86f4e-289e-4dab-9128-51ef4d9dca30',
          imageUrl:
            '/api/v1/public/menu-items/item-id/image?v=36e86f4e-289e-4dab-9128-51ef4d9dca30',
        },
      ],
    });

    expect(buildMenuPreview(uploaded)[0]?.imageSrc).toBe(
      '/api/v1/public/menu-items/item-id/image?v=36e86f4e-289e-4dab-9128-51ef4d9dca30',
    );
  });

  it('returns null without brandCode', () => {
    expect(buildBrandDetailProjection({ displayName: 'X' }, catalog)).toBeNull();
  });
});
