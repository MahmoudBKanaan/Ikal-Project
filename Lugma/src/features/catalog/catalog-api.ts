import { apiRequest } from '@/shared/api/http';
import type {
  PublicMenuCatalogResponse,
  PublicMenuCategoryResponse,
  PublicMenuItemDetailResponse,
  PublicMenuItemResponse,
} from '@/shared/api/generated/types.gen';
import { runtime } from '@/shared/config/runtime';

interface ApiEnvelope<T> {
  success?: boolean;
  data?: T;
}

export interface CatalogItem {
  item: PublicMenuItemResponse;
  detail: PublicMenuItemDetailResponse;
}

export interface CatalogData {
  categories: PublicMenuCategoryResponse[];
  items: CatalogItem[];
  outletIds: string[];
  salesChannelId?: string;
}

export interface HeroImage {
  id: string;
  imageUrl: string;
  altText: string;
  sortOrder: number;
  pixelWidth: number;
  pixelHeight: number;
}

const DETAIL_FALLBACK_CONCURRENCY = 4;

async function mapWithConcurrency<T, R>(
  values: readonly T[],
  limit: number,
  operation: (value: T) => Promise<R>,
): Promise<R[]> {
  const results = new Array<R>(values.length);
  let nextIndex = 0;
  async function worker() {
    while (nextIndex < values.length) {
      const index = nextIndex++;
      results[index] = await operation(values[index]!);
    }
  }
  await Promise.all(
    Array.from({ length: Math.min(limit, values.length) }, () => worker()),
  );
  return results;
}

export function normalizeCatalogSearch(value: string): string {
  return value
    .normalize('NFKD')
    .replace(
      /[\u0300-\u036f\u0610-\u061a\u064b-\u065f\u0670\u06d6-\u06ed]/g,
      '',
    )
    .replace(/ـ/g, '')
    .replace(/[إأآٱ]/g, 'ا')
    .replace(/ى/g, 'ي')
    .replace(/ؤ/g, 'و')
    .replace(/ئ/g, 'ي')
    .toLocaleLowerCase()
    .trim();
}

export function matchesCatalogSearch(
  entry: CatalogItem,
  categories: PublicMenuCategoryResponse[],
  query: string,
): boolean {
  const normalizedQuery = normalizeCatalogSearch(query);
  if (!normalizedQuery) return true;
  const category = categories.find(
    (candidate) => candidate.id === entry.item.menuCategoryId,
  );
  const searchable = [
    entry.item.displayName,
    entry.item.displayNameAr,
    entry.item.displayNameEn,
    entry.item.descriptionAr,
    entry.item.descriptionEn,
    category?.displayName,
    category?.nameAr,
    category?.nameEn,
  ]
    .filter(Boolean)
    .join(' ');
  return normalizeCatalogSearch(searchable).includes(normalizedQuery);
}

export function matchesLocalizedItemSearch(
  entry: CatalogItem,
  query: string,
  locale: 'ar' | 'en',
): boolean {
  const normalizedQuery = normalizeCatalogSearch(query);
  if (!normalizedQuery) return false;
  const searchable =
    locale === 'ar'
      ? [entry.item.displayNameAr, entry.item.descriptionAr]
      : [entry.item.displayNameEn, entry.item.descriptionEn];
  return normalizeCatalogSearch(searchable.filter(Boolean).join(' ')).includes(
    normalizedQuery,
  );
}

async function unwrap<T>(path: string): Promise<T> {
  const response = await apiRequest<ApiEnvelope<T>>(path);
  if (!response.data) throw new Error('Backend response data is missing');
  return response.data;
}

export async function loadHeroImages(): Promise<HeroImage[]> {
  const images = await unwrap<HeroImage[]>(
    `/api/v1/public/brands/${encodeURIComponent(runtime.brandCode)}/hero-images`,
  );
  if (!Array.isArray(images) || images.length < 1 || images.length > 10) {
    throw new Error('Backend hero carousel must contain 1–10 images');
  }
  return deduplicateHeroImages(
    images
      .map((image) => ({ ...image, imageUrl: heroImageUri(image.imageUrl) }))
      .sort((left, right) => left.sortOrder - right.sortOrder),
  );
}

/** Keep the first ordered slide for each physical image source. */
export function deduplicateHeroImages(
  images: readonly HeroImage[],
): HeroImage[] {
  const sources = new Set<string>();
  return images.filter((image) => {
    const source = image.imageUrl.trim().toLocaleLowerCase();
    if (sources.has(source)) return false;
    sources.add(source);
    return true;
  });
}

export function heroImageUri(value: string): string {
  const normalized = value.trim();
  if (/^https?:\/\//i.test(normalized)) return normalized;
  if (!normalized.startsWith('/')) throw new Error('Hero image URL is invalid');
  return `${runtime.apiUrl}${normalized}`;
}

export async function loadCatalog(): Promise<CatalogData> {
  const catalog = await unwrap<PublicMenuCatalogResponse>(
    `/api/v1/public/brands/${encodeURIComponent(runtime.brandCode)}/menu?salesChannelCode=${encodeURIComponent(runtime.salesChannelCode)}`,
  );
  const validItems = (catalog.items ?? []).filter(
    (item): item is PublicMenuItemResponse & { id: string } => Boolean(item.id),
  );
  const detailsById = new Map(
    (catalog.itemDetails ?? [])
      .filter((detail) => detail.item?.id)
      .map((detail) => [detail.item!.id!, detail]),
  );
  const missingItems = validItems.filter((item) => !detailsById.has(item.id));
  const fallbackDetails = await mapWithConcurrency(
    missingItems,
    DETAIL_FALLBACK_CONCURRENCY,
    async (item) => ({
      id: item.id,
      detail: await unwrap<PublicMenuItemDetailResponse>(
        `/api/v1/public/menu-items/${encodeURIComponent(item.id)}?salesChannelCode=${encodeURIComponent(runtime.salesChannelCode)}`,
      ),
    }),
  );
  fallbackDetails.forEach(({ id, detail }) => detailsById.set(id, detail));
  const items = validItems.map((item) => ({
    item,
    detail: detailsById.get(item.id)!,
  }));
  const outletIds = [
    ...new Set(
      items.flatMap((entry) =>
        (entry.detail.prices ?? [])
          .map((price) => price.outletId)
          .filter((id): id is string => Boolean(id)),
      ),
    ),
  ];
  return {
    categories: catalog.categories ?? [],
    items,
    outletIds,
    salesChannelId: catalog.salesChannelId,
  };
}

export function localizedItemName(
  item: PublicMenuItemResponse,
  locale: 'ar' | 'en',
): string {
  return (
    (locale === 'ar' ? item.displayNameAr : item.displayNameEn) ||
    item.displayName ||
    (locale === 'ar' ? 'صنف' : 'Item')
  );
}

export function localizedCategoryName(
  category: PublicMenuCategoryResponse,
  locale: 'ar' | 'en',
): string {
  return (
    (locale === 'ar' ? category.nameAr : category.nameEn) ||
    category.displayName ||
    (locale === 'ar' ? 'قسم' : 'Category')
  );
}

export type CatalogImageSize = 'original' | 320 | 640;

const CATALOG_IMAGE_PATH = /^(\/catalog(?:\/v1)?)\/([^/]+)\/images\/([^/]+)$/u;
const CATALOG_THUMB_PATH =
  /^(\/catalog(?:\/v1)?)\/([^/]+)\/thumbs\/(320|640)\/([^/]+)$/u;

export function catalogImageCacheKey(
  itemId: string | undefined,
  size: CatalogImageSize,
  uri: string | null,
) {
  return `${itemId ?? 'item'}:${size}:${uri ?? 'missing'}`;
}

export function stableFallbackSlot(
  itemId: string | undefined,
  fallbackIndex: number,
  slotCount: number,
) {
  if (slotCount <= 0) return 0;
  if (!itemId) return Math.abs(fallbackIndex) % slotCount;
  let hash = 0;
  for (let index = 0; index < itemId.length; index += 1) {
    hash = (hash * 31 + itemId.charCodeAt(index)) >>> 0;
  }
  return hash % slotCount;
}

export function menuItemImageUri(
  item: PublicMenuItemResponse,
  size: CatalogImageSize = 'original',
): string | null {
  const publicUrl = resolveMenuItemImageUri(item.imageUrl, size, true);
  if (publicUrl) return publicUrl;
  return resolveMenuItemImageUri(item.imageFileId, size, false);
}

function resolveMenuItemImageUri(
  source: string | undefined,
  size: CatalogImageSize,
  allowOriginalForRequestedSize: boolean,
): string | null {
  const value = source?.trim();
  if (!value) return null;
  if (/^https?:\/\//iu.test(value)) {
    try {
      const url = new URL(value);
      const rewritten = rewriteCatalogImagePath(url.pathname, size);
      if (!rewritten)
        return allowOriginalForRequestedSize || size === 'original'
          ? value
          : null;
      return `${url.origin}${rewritten}${url.search}`;
    } catch {
      return allowOriginalForRequestedSize || size === 'original'
        ? value
        : null;
    }
  }
  if (!value.startsWith('/')) return null;
  const rewritten = rewriteCatalogImagePath(value, size);
  if (!rewritten)
    return allowOriginalForRequestedSize || size === 'original'
      ? `${runtime.apiUrl}${value}`
      : null;
  return `${runtime.apiUrl}${rewritten}`;
}

export function rewriteCatalogImagePath(
  path: string,
  size: CatalogImageSize,
): string | null {
  const thumb = path.match(CATALOG_THUMB_PATH);
  if (thumb) {
    const [, , brand, , file] = thumb;
    return size === 'original'
      ? `/catalog/v1/${brand}/images/${file}`
      : `/catalog/v1/${brand}/thumbs/${size}/${file}`;
  }
  const image = path.match(CATALOG_IMAGE_PATH);
  if (!image) return null;
  const [, , brand, file] = image;
  return size === 'original'
    ? `/catalog/v1/${brand}/images/${file}`
    : `/catalog/v1/${brand}/thumbs/${size}/${file}`;
}

export function activePrice(
  entry: CatalogItem,
  outletId?: string,
  salesChannelId?: string,
) {
  const prices = (entry.detail.prices ?? []).filter(
    (price) => price.status === 'ACTIVE',
  );
  if (salesChannelId) {
    const compatible = prices.filter(
      (price) =>
        !price.salesChannelId || price.salesChannelId === salesChannelId,
    );
    if (!outletId) {
      return (
        compatible.find((price) => price.salesChannelId === salesChannelId) ??
        compatible.find((price) => !price.salesChannelId)
      );
    }
    return (
      compatible.find(
        (price) =>
          price.outletId === outletId &&
          price.salesChannelId === salesChannelId,
      ) ??
      compatible.find(
        (price) => price.outletId === outletId && !price.salesChannelId,
      ) ??
      compatible.find(
        (price) => !price.outletId && price.salesChannelId === salesChannelId,
      ) ??
      compatible.find((price) => !price.outletId && !price.salesChannelId)
    );
  }
  if (!outletId) return prices[0];
  return (
    prices.find((price) => price.outletId === outletId) ??
    prices.find((price) => !price.outletId)
  );
}

/** Resolve the concrete outlet required by a cart from a scoped or global price. */
export function cartOutletId(
  entry: CatalogItem,
  selectedOutletId?: string,
): string | undefined {
  if (selectedOutletId) return selectedOutletId;
  const priceOutletId = activePrice(entry)?.outletId;
  if (priceOutletId) return priceOutletId;
  return (entry.detail.availability ?? []).find((value) => value.available)
    ?.outletId;
}

export function isAvailable(entry: CatalogItem, outletId?: string): boolean {
  if (!outletId) return true;
  const availability = (entry.detail.availability ?? []).find(
    (value) => value.outletId === outletId,
  );
  return (
    availability?.available !== false && Boolean(activePrice(entry, outletId))
  );
}
