import type { BrandListFilters } from './brand-list-model';
import type { PublicBrandResponse } from '@shared/api/generated/types.gen';

/**
 * Brands list URL search + scroll restore (P-014).
 * Filters use stable projection fields only; scroll uses sessionStorage.
 */

export const BRANDS_SCROLL_SESSION_KEY = 'ikal.public.brands.scrollY';

export type BrandsSearch = Readonly<{
  type?: PublicBrandResponse['brandType'];
  positioning?: PublicBrandResponse['positioning'];
}>;

const BRAND_TYPES = new Set<string>([
  'DRIVE_THROUGH_CAFE',
  'TRADITIONAL_KITCHEN',
  'CASUAL_FAST_FOOD',
  'ONLINE_ORDERING_RESTAURANT',
  'GENERAL_RESTAURANT',
  'RESTAURANT',
  'CLOUD',
]);

const POSITIONINGS = new Set<string>(['CORE', 'VALUE', 'PREMIUM']);

export function parseBrandsSearch(search: Record<string, unknown>): BrandsSearch {
  const typeRaw = typeof search.type === 'string' ? search.type.trim() : '';
  const positioningRaw =
    typeof search.positioning === 'string' ? search.positioning.trim() : '';

  return {
    type: BRAND_TYPES.has(typeRaw)
      ? (typeRaw as PublicBrandResponse['brandType'])
      : undefined,
    positioning: POSITIONINGS.has(positioningRaw)
      ? (positioningRaw as PublicBrandResponse['positioning'])
      : undefined,
  };
}

export function brandsSearchFromFilters(filters: BrandListFilters): BrandsSearch {
  return {
    type: filters.brandType,
    positioning: filters.positioning,
  };
}

export function filtersFromBrandsSearch(search: BrandsSearch): BrandListFilters {
  return {
    brandType: search.type,
    positioning: search.positioning,
  };
}

export function saveBrandsScrollPosition(scrollY: number = window.scrollY): void {
  try {
    sessionStorage.setItem(BRANDS_SCROLL_SESSION_KEY, String(Math.max(0, Math.round(scrollY))));
  } catch {
    // private mode / blocked storage — skip quietly
  }
}

export function restoreBrandsScrollPosition(): void {
  try {
    const raw = sessionStorage.getItem(BRANDS_SCROLL_SESSION_KEY);
    if (raw === null) return;
    sessionStorage.removeItem(BRANDS_SCROLL_SESSION_KEY);
    const scrollY = Number(raw);
    if (!Number.isFinite(scrollY) || scrollY < 0) return;
    requestAnimationFrame(() => {
      window.scrollTo({ top: scrollY, left: 0, behavior: 'auto' });
    });
  } catch {
    // ignore
  }
}
