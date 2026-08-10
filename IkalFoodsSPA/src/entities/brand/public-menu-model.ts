import { parsePublicBrand } from './public-brand-model';

import type {
  PublicMenuCatalogResponse,
  PublicMenuCategoryResponse,
  PublicMenuItemResponse,
  PublicMenuResponse,
} from '@shared/api/generated/types.gen';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

function asNumber(value: unknown): number | undefined {
  return typeof value === 'number' && Number.isFinite(value) ? value : undefined;
}

/**
 * Parses public brand menu catalog.
 * Intentionally ignores prices, modifiers, offers, and availability (P-012).
 */
export function parsePublicMenuCatalog(data: unknown): PublicMenuCatalogResponse {
  if (!isRecord(data)) {
    throw new Error('Public brand menu projection must be an object.');
  }

  const menus = Array.isArray(data.menus)
    ? data.menus.filter(isRecord).map(
        (menu): PublicMenuResponse => ({
          id: asString(menu.id),
          brandId: asString(menu.brandId),
          nameEn: asString(menu.nameEn),
          nameAr: asString(menu.nameAr),
          displayName: asString(menu.displayName),
        }),
      )
    : [];

  const categories = Array.isArray(data.categories)
    ? data.categories.filter(isRecord).map(
        (category): PublicMenuCategoryResponse => ({
          id: asString(category.id),
          menuId: asString(category.menuId),
          parentCategoryId: asString(category.parentCategoryId),
          nameEn: asString(category.nameEn),
          nameAr: asString(category.nameAr),
          displayName: asString(category.displayName),
          sortOrder: asNumber(category.sortOrder),
        }),
      )
    : [];

  const items = Array.isArray(data.items)
    ? data.items.filter(isRecord).map(
        (item): PublicMenuItemResponse => ({
          id: asString(item.id),
          brandId: asString(item.brandId),
          menuId: asString(item.menuId),
          menuCategoryId: asString(item.menuCategoryId),
          displayNameEn: asString(item.displayNameEn),
          displayNameAr: asString(item.displayNameAr),
          displayName: asString(item.displayName),
          descriptionEn: asString(item.descriptionEn),
          descriptionAr: asString(item.descriptionAr),
          displayDescription: asString(item.displayDescription),
          // imageFileId may be present; no public asset resolver invents URLs
          imageFileId: asString(item.imageFileId),
          // prep/station are operational — omit from public SPA preview (P-012 spirit)
        }),
      )
    : [];

  return {
    brand: data.brand !== undefined ? parsePublicBrand(data.brand) : undefined,
    menus,
    categories,
    items,
  };
}
