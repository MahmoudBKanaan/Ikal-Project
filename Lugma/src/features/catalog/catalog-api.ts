import { apiRequest } from '@/shared/api/http';
import type { PublicMenuCatalogResponse, PublicMenuCategoryResponse, PublicMenuItemDetailResponse, PublicMenuItemResponse } from '@/shared/api/generated/types.gen';
import { runtime } from '@/shared/config/runtime';

interface ApiEnvelope<T> { success?: boolean; data?: T }

export interface CatalogItem {
  item: PublicMenuItemResponse;
  detail: PublicMenuItemDetailResponse;
}

export interface CatalogData {
  categories: PublicMenuCategoryResponse[];
  items: CatalogItem[];
  outletIds: string[];
}

async function unwrap<T>(path: string): Promise<T> {
  const response = await apiRequest<ApiEnvelope<T>>(path);
  if (!response.data) throw new Error('Backend response data is missing');
  return response.data;
}

export async function loadCatalog(): Promise<CatalogData> {
  const catalog = await unwrap<PublicMenuCatalogResponse>('/api/v1/public/brands/LUQMA/menu');
  const validItems = (catalog.items ?? []).filter((item): item is PublicMenuItemResponse & { id: string } => Boolean(item.id));
  const detailsById = new Map((catalog.itemDetails ?? [])
    .filter(detail => detail.item?.id)
    .map(detail => [detail.item!.id!, detail]));
  const missingItems = validItems.filter(item => !detailsById.has(item.id));
  const fallbackDetails = await Promise.all(missingItems.map(async item => ({
    id: item.id,
    detail: await unwrap<PublicMenuItemDetailResponse>(`/api/v1/public/menu-items/${encodeURIComponent(item.id)}`),
  })));
  fallbackDetails.forEach(({ id, detail }) => detailsById.set(id, detail));
  const items = validItems.map(item => ({ item, detail: detailsById.get(item.id)! }));
  const outletIds = [...new Set(items.flatMap(entry => (entry.detail.prices ?? []).map(price => price.outletId).filter((id): id is string => Boolean(id))))];
  return { categories: catalog.categories ?? [], items, outletIds };
}

export function localizedItemName(item: PublicMenuItemResponse, locale: 'ar' | 'en'): string {
  return (locale === 'ar' ? item.displayNameAr : item.displayNameEn) || item.displayName || (locale === 'ar' ? 'صنف' : 'Item');
}

export function localizedCategoryName(category: PublicMenuCategoryResponse, locale: 'ar' | 'en'): string {
  return (locale === 'ar' ? category.nameAr : category.nameEn) || category.displayName || (locale === 'ar' ? 'قسم' : 'Category');
}

export function menuItemImageUri(item: PublicMenuItemResponse): string | null {
  const value = item.imageFileId?.trim();
  if (!value) return null;
  if (/^https?:\/\//i.test(value)) return value;
  return value.startsWith('/') ? `${runtime.apiUrl}${value}` : null;
}

export function activePrice(entry: CatalogItem, outletId?: string) {
  const prices = (entry.detail.prices ?? []).filter(price => price.status === 'ACTIVE');
  return prices.find(price => price.outletId === outletId) ?? prices[0];
}

export function isAvailable(entry: CatalogItem, outletId?: string): boolean {
  if (!outletId) return true;
  const availability = (entry.detail.availability ?? []).find(value => value.outletId === outletId);
  return availability?.available !== false && Boolean(activePrice(entry, outletId));
}
