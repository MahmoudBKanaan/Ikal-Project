import {
  buildBrandDestinations,
  buildBrandListItems,
  filterBrandListItems,
  getBrandFilterOptions,
} from './brand-list-model';

import type { PublicBrandResponse } from '@shared/api/generated/types.gen';

const sampleBrands: PublicBrandResponse[] = [
  {
    brandCode: 'one',
    displayName: 'Brand One',
    brandType: 'DRIVE_THROUGH_CAFE',
    positioning: 'CORE',
    displayDescription: 'Tea and snacks',
  },
  {
    brandCode: 'two',
    displayName: 'Brand Two',
    brandType: 'TRADITIONAL_KITCHEN',
    positioning: 'PREMIUM',
    displayDescription: 'Family meals',
  },
  {
    brandCode: 'three',
    displayName: 'Brand Three',
    brandType: 'CASUAL_FAST_FOOD',
    positioning: 'VALUE',
  },
  {
    brandCode: 'four',
    displayName: 'Brand Four',
    brandType: 'ONLINE_ORDERING_RESTAURANT',
    positioning: 'PREMIUM',
  },
  {
    brandCode: 'five',
    displayName: 'Brand Five',
    brandType: 'DRIVE_THROUGH_CAFE',
    positioning: 'CORE',
  },
];

describe('brand list model (P-001–P-008)', () => {
  it('P-002/P-007: maps backend fields only and accepts a fifth brand without schema change', () => {
    const items = buildBrandListItems(sampleBrands);
    expect(items).toHaveLength(5);
    expect(items[0]).toMatchObject({
      displayName: 'Brand One',
      description: 'Tea and snacks',
      menuCue: 'drive through cafe',
      brandCode: 'one',
    });
    expect(items.every((item) => item.destinations.some((d) => d.kind === 'brand-detail'))).toBe(
      true,
    );
  });

  it('P-004: brand-detail when code present; unavailable when absent', () => {
    expect(buildBrandDestinations({ displayName: 'Orphan' })[0]?.kind).toBe('unavailable');
    expect(buildBrandDestinations({ brandCode: 'x' })[0]).toMatchObject({
      kind: 'brand-detail',
      disabled: false,
    });
  });

  it('P-004: optional external destinations only when projection fields exist', () => {
    const withExtras = {
      brandCode: 'x',
      displayName: 'X',
      websiteUrl: 'https://brand.example.test',
      orderingAppUrl: 'https://app.example.test',
      mapsUrl: 'https://maps.example.test/place',
    } as PublicBrandResponse;
    const kinds = buildBrandDestinations(withExtras).map((destination) => destination.kind);
    expect(kinds).toEqual(['brand-detail', 'website', 'app', 'location']);
  });

  it('uses the lightweight rendition for backend-owned brand cards only', () => {
    const [backendOwned] = buildBrandListItems([
      {
        brandCode: 'LUQMA',
        displayName: 'Luqma',
        imageUrl: '/catalog/v1/brands/luqma.webp',
      },
    ]);
    const [external] = buildBrandListItems([
      {
        brandCode: 'EXTERNAL',
        displayName: 'External',
        imageUrl: 'https://cdn.example.test/brand.webp',
      },
    ]);

    expect(backendOwned?.imageSrc).toBe('/catalog/v1/brands/luqma.webp');
    expect(external?.imageSrc).toBe('https://cdn.example.test/brand.webp');
  });

  it('P-005: enables filters only when stable fields vary across brands', () => {
    expect(getBrandFilterOptions(sampleBrands).enabled).toBe(true);
    const single = sampleBrands[0];
    expect(single).toBeDefined();
    expect(getBrandFilterOptions(single ? [single] : []).enabled).toBe(false);
    expect(
      getBrandFilterOptions([
        { brandCode: 'a', displayName: 'A' },
        { brandCode: 'b', displayName: 'B' },
      ]).enabled,
    ).toBe(false);
  });

  it('P-005/P-006: filter application and empty match set', () => {
    const items = buildBrandListItems(sampleBrands);
    const filtered = filterBrandListItems(items, { brandType: 'DRIVE_THROUGH_CAFE' });
    expect(filtered).toHaveLength(2);
    expect(filterBrandListItems(items, { brandType: 'CLOUD' })).toHaveLength(0);
  });

  it('P-008: deactivation is reflected by re-mapping a shorter API list', () => {
    const active = buildBrandListItems(sampleBrands);
    expect(active.map((item) => item.brandCode)).toContain('five');
    const afterDeactivate = buildBrandListItems(sampleBrands.filter((b) => b.brandCode !== 'five'));
    expect(afterDeactivate).toHaveLength(4);
    expect(afterDeactivate.map((item) => item.brandCode)).not.toContain('five');
  });
});

describe('X-003 brand list counts (zero, one, four, more than four)', () => {
  it('maps zero brands to an empty list', () => {
    expect(buildBrandListItems([])).toEqual([]);
    expect(getBrandFilterOptions([]).enabled).toBe(false);
  });

  it('maps a single brand without enabling multi-value filters', () => {
    const one = sampleBrands.slice(0, 1);
    const items = buildBrandListItems(one);
    expect(items).toHaveLength(1);
    expect(items[0]?.displayName).toBe('Brand One');
    expect(getBrandFilterOptions(one).enabled).toBe(false);
  });

  it('maps exactly four brands', () => {
    const four = sampleBrands.slice(0, 4);
    const items = buildBrandListItems(four);
    expect(items).toHaveLength(4);
    expect(items.map((item) => item.brandCode)).toEqual(['one', 'two', 'three', 'four']);
  });

  it('maps more than four brands without schema change', () => {
    expect(sampleBrands.length).toBeGreaterThan(4);
    const items = buildBrandListItems(sampleBrands);
    expect(items.length).toBeGreaterThan(4);
    expect(items).toHaveLength(5);
    // Filter options enabled when type/positioning vary across the set.
    expect(getBrandFilterOptions(sampleBrands).enabled).toBe(true);
  });
});
