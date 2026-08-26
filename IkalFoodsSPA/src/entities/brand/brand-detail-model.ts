import { buildBrandDestinations, type BrandDestination } from './brand-list-model';

import type {
  PublicBrandResponse,
  PublicMenuCatalogResponse,
  PublicMenuItemResponse,
} from '@shared/api/generated/types.gen';

/**
 * Brand Detail view model (P-009–P-012).
 * Never invents hours, locations, prices, offers, open status, or ordering.
 */

export type MenuPreviewItem = Readonly<{
  id: string;
  name: string;
  description?: string;
  categoryLabel?: string;
  imageSrc?: string;
}>;

export type MenuPreviewSection = Readonly<{
  id: string;
  label?: string;
  items: readonly MenuPreviewItem[];
}>;

export type BrandDetailProjection = Readonly<{
  brandCode: string;
  displayName: string;
  story?: string;
  positioning?: PublicBrandResponse['positioning'];
  brandType?: PublicBrandResponse['brandType'];
  menuCue?: string;
  imageSrc?: string;
  socialDestinations: Readonly<{
    instagram?: string;
    tiktok?: string;
    whatsapp?: string;
    snapchat?: string;
  }>;
  destinations: readonly BrandDestination[];
  menuPreview: readonly MenuPreviewItem[];
  menuPreviewSections: readonly MenuPreviewSection[];
  /** Always false — no public outlet/hours contract in OpenAPI (P-011). */
  hasLocationHours: false;
  /** Always false — SPA never derives open status (P-012). */
  hasOpenStatus: false;
  /** Always false — no prices/offers/reviews on this surface (P-012). */
  hasCommercialSignals: false;
}>;

function firstNonEmpty(...values: (string | undefined)[]): string | undefined {
  for (const value of values) {
    const trimmed = value?.trim();
    if (trimmed) return trimmed;
  }
  return undefined;
}

function formatEnumLabel(value: string): string {
  return value.replaceAll('_', ' ').toLowerCase();
}

function categoryLabelForItem(
  item: PublicMenuItemResponse,
  catalog: PublicMenuCatalogResponse,
): string | undefined {
  const categoryId = item.menuCategoryId?.trim();
  if (!categoryId || !catalog.categories?.length) return undefined;
  const category = catalog.categories.find((entry) => entry.id === categoryId);
  return firstNonEmpty(category?.displayName, category?.nameEn, category?.nameAr);
}

export function buildMenuPreview(
  catalog: PublicMenuCatalogResponse | null | undefined,
): readonly MenuPreviewItem[] {
  if (!catalog?.items?.length) return [];

  const sortedCategories = [...(catalog.categories ?? [])].sort(
    (left, right) => (left.sortOrder ?? 0) - (right.sortOrder ?? 0),
  );
  const categoryOrder = new Map(
    sortedCategories.map((category, index) => [category.id ?? '', index]),
  );

  const sortedItems = [...catalog.items].sort((left, right) => {
    const leftOrder = categoryOrder.get(left.menuCategoryId ?? '') ?? Number.MAX_SAFE_INTEGER;
    const rightOrder = categoryOrder.get(right.menuCategoryId ?? '') ?? Number.MAX_SAFE_INTEGER;
    if (leftOrder !== rightOrder) return leftOrder - rightOrder;
    const leftName = firstNonEmpty(left.displayName, left.displayNameEn, left.displayNameAr) ?? '';
    const rightName =
      firstNonEmpty(right.displayName, right.displayNameEn, right.displayNameAr) ?? '';
    return leftName.localeCompare(rightName);
  });

  const preview: MenuPreviewItem[] = [];
  for (const [index, item] of sortedItems.entries()) {
    const name = firstNonEmpty(item.displayName, item.displayNameEn, item.displayNameAr);
    if (!name) continue;
    // P-012: name + description only — never price, availability, prep, offers
    preview.push({
      id: item.id ?? `menu-item-${String(index)}`,
      name,
      description: firstNonEmpty(item.displayDescription, item.descriptionEn, item.descriptionAr),
      categoryLabel: categoryLabelForItem(item, catalog),
      imageSrc: firstNonEmpty(item.imageUrl, item.imageFileId),
    });
  }
  return preview;
}

export function buildMenuPreviewSections(
  items: readonly MenuPreviewItem[],
): readonly MenuPreviewSection[] {
  const sections = new Map<string, MenuPreviewItem[]>();
  for (const item of items) {
    const label = item.categoryLabel?.trim() ?? '';
    const sectionItems = sections.get(label) ?? [];
    sectionItems.push(item);
    sections.set(label, sectionItems);
  }
  return [...sections.entries()].map(([label, sectionItems], index) => ({
    id: `menu-section-${String(index)}`,
    label: label || undefined,
    items: sectionItems,
  }));
}

export function buildBrandDetailProjection(
  brand: PublicBrandResponse,
  menuCatalog?: PublicMenuCatalogResponse | null,
): BrandDetailProjection | null {
  const brandCode = brand.brandCode?.trim();
  if (!brandCode) return null;

  const displayName =
    firstNonEmpty(brand.displayName, brand.nameEn, brand.nameAr, brandCode) ?? brandCode;

  const menuPreview = buildMenuPreview(menuCatalog);

  return {
    brandCode,
    displayName,
    story: firstNonEmpty(brand.displayDescription, brand.descriptionEn, brand.descriptionAr),
    positioning: brand.positioning,
    brandType: brand.brandType,
    menuCue: brand.brandType ? formatEnumLabel(brand.brandType) : undefined,
    imageSrc: firstNonEmpty(brand.imageUrl),
    socialDestinations: {
      instagram: firstNonEmpty(brand.instagramUrl),
      tiktok: firstNonEmpty(brand.tiktokUrl),
      whatsapp: firstNonEmpty(brand.whatsappUrl),
      snapchat: firstNonEmpty(brand.snapchatUrl),
    },
    destinations: buildBrandDestinations(brand),
    menuPreview,
    menuPreviewSections: buildMenuPreviewSections(menuPreview),
    hasLocationHours: false,
    hasOpenStatus: false,
    hasCommercialSignals: false,
  };
}

/** Forbidden UI signals that must never appear from SPA-derived logic. */
/** Word-boundary checks for SPA-derived commercial/hours claims in rendered copy. */
export const BRAND_DETAIL_FORBIDDEN_SIGNAL_PATTERN =
  /\bopen now\b|\bclosed now\b|\bopening hours\b|\bprice\b|\bsar\s*\d|\boffer\b|\bdiscount\b|\breview\b|\brating\b|\badd to cart\b|\bcheckout\b/iu;
