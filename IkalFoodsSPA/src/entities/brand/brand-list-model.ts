import type { PublicBrandResponse } from '@shared/api/generated/types.gen';

/**
 * Brands list view model (P-001–P-005).
 * Only uses public brand projection fields — never invents marks, URLs, or destinations.
 */

export type BrandDestinationKind =
  | 'brand-detail'
  | 'website'
  | 'app'
  | 'location'
  | 'unavailable';

export type BrandDestination = Readonly<{
  kind: BrandDestinationKind;
  /** Accessible action label (chrome or projection-derived). */
  labelKey:
    | 'viewBrand'
    | 'viewWebsite'
    | 'openApp'
    | 'findBranch'
    | 'unavailable';
  /** Internal path or absolute http(s) URL when actionable. */
  href?: string;
  /** True when the control must not navigate (P-004). */
  disabled: boolean;
}>;

export type BrandListItem = Readonly<{
  id: string;
  brandCode?: string;
  displayName: string;
  description?: string;
  /** Menu/category direction from `brandType` only (backend enum). */
  menuCue?: string;
  positioning?: PublicBrandResponse['positioning'];
  brandType?: PublicBrandResponse['brandType'];
  /** Image URL only when present on an extended projection field — never invented. */
  imageSrc?: string;
  destinations: readonly BrandDestination[];
  source: PublicBrandResponse;
}>;

export type BrandListFilters = Readonly<{
  brandType?: PublicBrandResponse['brandType'];
  positioning?: PublicBrandResponse['positioning'];
}>;

export type BrandFilterOptions = Readonly<{
  /** True only when projection supplies stable filter values worth exposing (P-005). */
  enabled: boolean;
  brandTypes: readonly NonNullable<PublicBrandResponse['brandType']>[];
  positionings: readonly NonNullable<PublicBrandResponse['positioning']>[];
}>;

function formatEnumLabel(value: string): string {
  return value.replaceAll('_', ' ').toLowerCase();
}

/**
 * Optional image keys are intentionally not on the frozen OpenAPI type.
 * Never invent URLs — only accept safe relative/http values if backend adds them later
 * without a client regeneration (defensive passthrough of unknown string fields).
 */
function readOptionalImage(brand: PublicBrandResponse): string | undefined {
  const record = brand as PublicBrandResponse & Record<string, unknown>;
  for (const key of ['imageUrl', 'heroImageUrl', 'logoUrl', 'markUrl'] as const) {
    const value = record[key];
    if (typeof value !== 'string') continue;
    const trimmed = value.trim();
    if (!trimmed) continue;
    if (trimmed.startsWith('/') || /^https?:\/\//iu.test(trimmed)) return trimmed;
  }
  return undefined;
}

function readOptionalExternal(
  brand: PublicBrandResponse,
  keys: readonly string[],
): string | undefined {
  const record = brand as PublicBrandResponse & Record<string, unknown>;
  for (const key of keys) {
    const value = record[key];
    if (typeof value !== 'string') continue;
    const trimmed = value.trim();
    if (/^https?:\/\//iu.test(trimmed)) return trimmed;
  }
  return undefined;
}

export function buildBrandDestinations(brand: PublicBrandResponse): BrandDestination[] {
  const destinations: BrandDestination[] = [];
  const code = brand.brandCode?.trim();

  if (code) {
    destinations.push({
      kind: 'brand-detail',
      labelKey: 'viewBrand',
      href: `/brands/${encodeURIComponent(code)}`,
      disabled: false,
    });
  }

  const website = readOptionalExternal(brand, ['websiteUrl', 'publicWebsiteUrl']);
  if (website) {
    destinations.push({
      kind: 'website',
      labelKey: 'viewWebsite',
      href: website,
      disabled: false,
    });
  }

  const app = readOptionalExternal(brand, ['orderingAppUrl', 'appUrl']);
  if (app) {
    destinations.push({
      kind: 'app',
      labelKey: 'openApp',
      href: app,
      disabled: false,
    });
  }

  const location = readOptionalExternal(brand, ['locationUrl', 'mapsUrl', 'branchFinderUrl']);
  if (location) {
    destinations.push({
      kind: 'location',
      labelKey: 'findBranch',
      href: location,
      disabled: false,
    });
  }

  if (destinations.length === 0) {
    destinations.push({
      kind: 'unavailable',
      labelKey: 'unavailable',
      disabled: true,
    });
  }

  return destinations;
}

function firstNonEmpty(...values: (string | undefined)[]): string | undefined {
  for (const value of values) {
    const trimmed = value?.trim();
    if (trimmed) return trimmed;
  }
  return undefined;
}

export function toBrandListItem(brand: PublicBrandResponse, index: number): BrandListItem {
  const code = brand.brandCode?.trim();
  const displayName =
    firstNonEmpty(brand.displayName, brand.nameEn, brand.nameAr, code) ??
    `brand-${String(index)}`;

  return {
    id: code ?? `brand-index-${String(index)}`,
    brandCode: code,
    displayName,
    description: firstNonEmpty(
      brand.displayDescription,
      brand.descriptionEn,
      brand.descriptionAr,
    ),
    menuCue: brand.brandType ? formatEnumLabel(brand.brandType) : undefined,
    positioning: brand.positioning,
    brandType: brand.brandType,
    imageSrc: readOptionalImage(brand),
    destinations: buildBrandDestinations(brand),
    source: brand,
  };
}

/** Pure list mapping — any length including 0 and 5+ without code changes (P-007). */
export function buildBrandListItems(
  brands: readonly PublicBrandResponse[],
): readonly BrandListItem[] {
  return brands.map((brand, index) => toBrandListItem(brand, index));
}

export function getBrandFilterOptions(
  brands: readonly PublicBrandResponse[],
): BrandFilterOptions {
  const brandTypes = [
    ...new Set(
      brands
        .map((brand) => brand.brandType)
        .filter((value): value is NonNullable<PublicBrandResponse['brandType']> => Boolean(value)),
    ),
  ].sort();
  const positionings = [
    ...new Set(
      brands
        .map((brand) => brand.positioning)
        .filter(
          (value): value is NonNullable<PublicBrandResponse['positioning']> => Boolean(value),
        ),
    ),
  ].sort();

  // P-005: only enable when stable projection fields actually vary enough to help browsing
  const enabled =
    brands.length > 1 && (brandTypes.length > 1 || positionings.length > 1);

  return { enabled, brandTypes, positionings };
}

export function filterBrandListItems(
  items: readonly BrandListItem[],
  filters: BrandListFilters,
): readonly BrandListItem[] {
  return items.filter((item) => {
    if (filters.brandType && item.brandType !== filters.brandType) return false;
    if (filters.positioning && item.positioning !== filters.positioning) return false;
    return true;
  });
}

export function formatBrandFilterLabel(value: string): string {
  return formatEnumLabel(value);
}
