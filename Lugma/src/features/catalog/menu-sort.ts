import type { CatalogItem } from './catalog-api';

export type MenuSort =
  | 'default'
  | 'rating-high'
  | 'price-low'
  | 'price-high'
  | 'prep-fast';

export const MENU_SORT_OPTIONS = [
  { id: 'default', icon: 0, ar: 'الأكثر طلباً', en: 'Most ordered' },
  { id: 'rating-high', icon: 1, ar: 'الأعلى تقييماً', en: 'Highest rated' },
  { id: 'price-low', icon: 2, ar: 'الأدنى سعراً', en: 'Lowest price' },
  { id: 'price-high', icon: 3, ar: 'الأعلى سعراً', en: 'Highest price' },
  { id: 'prep-fast', icon: 4, ar: 'الأسرع تحضيراً', en: 'Fastest preparation' },
] as const satisfies ReadonlyArray<{
  id: MenuSort;
  icon: number;
  ar: string;
  en: string;
}>;

export interface MenuRatingSortKey {
  average?: number | string;
  total?: number;
}

export function sortMenuItems(
  items: readonly CatalogItem[],
  sort: MenuSort,
  keys: {
    priceById?: Readonly<Record<string, number>>;
    ratingById?: Readonly<Record<string, MenuRatingSortKey>>;
  } = {},
): CatalogItem[] {
  if (sort === 'default') return [...items];
  return items
    .map((entry, index) => ({ entry, index }))
    .sort((left, right) => {
      const compared =
        sort === 'price-low' || sort === 'price-high'
          ? compareFinite(
              keys.priceById?.[catalogId(left.entry)],
              keys.priceById?.[catalogId(right.entry)],
              sort === 'price-high',
            )
          : sort === 'rating-high'
            ? compareRating(
                keys.ratingById?.[catalogId(left.entry)],
                keys.ratingById?.[catalogId(right.entry)],
              )
            : compareFinite(
                prepMinutes(left.entry),
                prepMinutes(right.entry),
                false,
              );
      if (compared !== 0) return compared;
      return left.index - right.index;
    })
    .map(({ entry }) => entry);
}

function catalogId(entry: CatalogItem): string {
  return entry.item.id ?? '';
}

function prepMinutes(entry: CatalogItem): number | undefined {
  const value = entry.item.estimatedPrepMinutes;
  return typeof value === 'number' && Number.isFinite(value) ? value : undefined;
}

function compareRating(
  left: MenuRatingSortKey | undefined,
  right: MenuRatingSortKey | undefined,
): number {
  const leftScore = ratingScore(left);
  const rightScore = ratingScore(right);
  if (leftScore === undefined && rightScore === undefined) return 0;
  if (leftScore === undefined) return 1;
  if (rightScore === undefined) return -1;
  if (rightScore.average !== leftScore.average) {
    return rightScore.average - leftScore.average;
  }
  return rightScore.total - leftScore.total;
}

function ratingScore(
  feed: MenuRatingSortKey | undefined,
): { average: number; total: number } | undefined {
  const total = Number(feed?.total ?? 0);
  const average = Number(feed?.average);
  if (!Number.isFinite(average) || total <= 0) return undefined;
  return { average, total };
}

function compareFinite(
  left: number | undefined,
  right: number | undefined,
  descending: boolean,
): number {
  const leftOk = typeof left === 'number' && Number.isFinite(left);
  const rightOk = typeof right === 'number' && Number.isFinite(right);
  if (!leftOk && !rightOk) return 0;
  if (!leftOk) return 1;
  if (!rightOk) return -1;
  return descending ? right - left : left - right;
}
