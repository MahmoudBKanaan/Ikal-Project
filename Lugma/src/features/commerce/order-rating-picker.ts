import type { CatalogItem } from '@/features/catalog/catalog-api';
import type { PublicMenuItemResponse } from '@/shared/api/generated/types.gen';
import type { CustomerOrderItem } from './commerce-api';

const skippedLineStatuses = new Set(['CANCELLED']);

export function canRateOrder(status: string): boolean {
  return status === 'COMPLETED';
}

export function ratingItemRoute(orderId: string, menuItemId: string) {
  return {
    pathname: '/menu/items/[id]/reviews' as const,
    params: { id: menuItemId, orderId },
  };
}

export type RatingPickerRow = {
  lineId: string;
  menuItemId: string;
  name: string;
  quantity: number;
  catalogItem: PublicMenuItemResponse;
};

export function ratingPickerRows(
  items: readonly CustomerOrderItem[],
  catalogItems: CatalogItem[] | undefined,
  locale: 'ar' | 'en',
): RatingPickerRow[] {
  const rows = new Map<string, RatingPickerRow>();
  for (const item of items) {
    const menuItemId = item.menuItemId?.trim();
    if (!menuItemId || skippedLineStatuses.has(item.status)) continue;
    const published = catalogItems?.find(
      (entry) => entry.item.id === menuItemId,
    )?.item;
    const existing = rows.get(menuItemId);
    if (existing) {
      existing.quantity += item.quantity;
      continue;
    }
    rows.set(menuItemId, {
      lineId: item.id,
      menuItemId,
      name: rateableItemName(item, published, locale),
      quantity: item.quantity,
      catalogItem: published ?? { id: menuItemId },
    });
  }
  return [...rows.values()];
}

function rateableItemName(
  item: CustomerOrderItem,
  published: PublicMenuItemResponse | undefined,
  locale: 'ar' | 'en',
): string {
  const snapshot = (locale === 'ar' ? item.nameAr : item.nameEn)?.trim();
  if (snapshot) return snapshot;
  const other = (locale === 'ar' ? item.nameEn : item.nameAr)?.trim();
  if (other) return other;
  if (published) {
    const catalogName = (
      (locale === 'ar' ? published.displayNameAr : published.displayNameEn) ||
      published.displayName ||
      ''
    ).trim();
    if (catalogName) return catalogName;
  }
  return item.menuItemId;
}
