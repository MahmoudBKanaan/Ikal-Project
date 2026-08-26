import type { PublicMenuCategoryResponse } from '@/shared/api/generated/types.gen';
import { runtime } from '@/shared/config/runtime';

export type CatalogCategoryDefinition = {
  readonly key: string;
  readonly ar: string;
  readonly en: string;
  readonly iconUrl: string | null;
};

function publicIconUrl(value: string | undefined): string | null {
  const iconUrl = value?.trim();
  if (!iconUrl) return null;
  if (/^https?:\/\//i.test(iconUrl)) return iconUrl;
  return `${runtime.apiUrl}${iconUrl.startsWith('/') ? iconUrl : `/${iconUrl}`}`;
}

export function definitionForCategory(
  category: PublicMenuCategoryResponse,
): CatalogCategoryDefinition {
  return {
    key:
      category.id ??
      `${category.menuId ?? 'menu'}-${category.sortOrder ?? 0}-${category.nameEn ?? category.nameAr ?? 'category'}`,
    ar: category.nameAr ?? category.displayName ?? category.nameEn ?? 'فئة',
    en:
      category.nameEn ?? category.displayName ?? category.nameAr ?? 'Category',
    iconUrl: publicIconUrl(category.iconUrl),
  };
}

export function orderedCatalogCategories(
  categories: PublicMenuCategoryResponse[],
) {
  return categories
    .filter((category) => !category.parentCategoryId)
    .sort(
      (left, right) =>
        (left.sortOrder ?? Number.MAX_SAFE_INTEGER) -
          (right.sortOrder ?? Number.MAX_SAFE_INTEGER) ||
        (left.nameEn ?? left.nameAr ?? '').localeCompare(
          right.nameEn ?? right.nameAr ?? '',
        ),
    )
    .map((category) => ({
      definition: definitionForCategory(category),
      category,
    }));
}
