import type { CatalogItem } from '@/features/catalog/catalog-api';
import type { PublicMenuItemResponse } from '@/shared/api/generated/types.gen';
import type { CustomerOrderSummary } from './commerce-api';

export function orderHistoryCatalogItem(
  order: Pick<
    CustomerOrderSummary,
    'firstItemMenuItemId' | 'firstItemImageFileId'
  >,
  catalogItems: CatalogItem[] | undefined,
): PublicMenuItemResponse | null {
  const menuItemId = order.firstItemMenuItemId?.trim();
  if (!menuItemId) return null;
  const published = catalogItems?.find(
    (entry) => entry.item.id === menuItemId,
  )?.item;
  if (published) return published;
  return {
    id: menuItemId,
    imageFileId: order.firstItemImageFileId?.trim() || undefined,
  };
}
