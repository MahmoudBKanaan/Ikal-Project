import type { RatingFeed } from './commerce-api';

export function itemRatingQueryKey(menuItemId?: string, locale?: string) {
  return locale === undefined
    ? (['mobile', 'public', 'ratings', menuItemId] as const)
    : (['mobile', 'public', 'ratings', menuItemId, locale] as const);
}

/** Compact item-page value from the public ratings feed. Empty feeds stay "—". */
export function formatItemRatingCard(feed?: RatingFeed | null): string {
  const total = feed?.total ?? feed?.ratings?.length ?? 0;
  if (!feed || total <= 0) return '—';
  const average = Number(feed.average);
  if (Number.isFinite(average)) return average.toFixed(1);
  const scores = (feed.ratings ?? [])
    .map((review) => Number(review.rating))
    .filter((score) => Number.isFinite(score) && score > 0);
  if (!scores.length) return '—';
  const mean = scores.reduce((sum, score) => sum + score, 0) / scores.length;
  return mean.toFixed(1);
}
