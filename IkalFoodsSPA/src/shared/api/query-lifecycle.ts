import { isPublicQueryKey, isQueryForLocale, type PublicQueryRoute } from './query-keys';

import type { SupportedLocale } from '@shared/i18n/locale';
import type { QueryClient } from '@tanstack/react-query';

/**
 * Cancel obsolete public queries during navigation and locale changes (L-016).
 * Pair with queryFn `signal` so the generated client aborts in-flight fetches.
 */

export type NavigationCancelOptions = Readonly<{
  /** Routes still allowed to keep in-flight work (usually the destination). */
  activeRoutes: readonly PublicQueryRoute[];
  /** When set, cancel queries for every other locale partition immediately. */
  activeLocale?: SupportedLocale;
}>;

/**
 * Cancels in-flight queries that are not for the active route set.
 * Shared layout reads (brands teaser on home, etc.) should list every active route.
 */
export async function cancelObsoletePublicQueries(
  queryClient: QueryClient,
  options: NavigationCancelOptions,
): Promise<void> {
  const active = new Set(options.activeRoutes);

  await queryClient.cancelQueries({
    predicate: (query) => {
      const key = query.queryKey;
      if (!isPublicQueryKey(key)) {
        // Non-structured keys: cancel only when locale partition is stale.
        if (options.activeLocale && key[0] === 'locale' && key[1] !== options.activeLocale) {
          return true;
        }
        return false;
      }

      if (options.activeLocale && key[1] !== options.activeLocale) {
        return true;
      }

      return !active.has(key[3]);
    },
  });
}

/** Full cancel used on locale switch before refetching the destination partition. */
export async function cancelAllPublicQueries(queryClient: QueryClient): Promise<void> {
  await queryClient.cancelQueries({
    predicate: (query) => query.queryKey[0] === 'locale',
  });
}

export async function cancelLocalePartition(
  queryClient: QueryClient,
  locale: SupportedLocale,
): Promise<void> {
  await queryClient.cancelQueries({
    predicate: (query) => isQueryForLocale(query.queryKey, locale),
  });
}

/**
 * Map pathname to retained public query routes for cancel scope.
 */
export function routesForPathname(pathname: string): readonly PublicQueryRoute[] {
  const normalized = pathname.replace(/\/+$/u, '') || '/';

  if (normalized === '/') return ['home'];
  if (normalized === '/about') return ['about'];
  if (normalized === '/brands') return ['brands'];
  if (/^\/brands\/[^/]+$/u.test(normalized)) return ['brand-detail', 'brands'];
  if (normalized === '/services') return ['services'];
  if (normalized === '/contact') return ['contact'];
  if (normalized === '/careers') return ['careers'];
  if (/^\/careers\/[^/]+\/apply$/u.test(normalized)) {
    return ['job-application', 'job-detail', 'careers'];
  }
  if (/^\/careers\/[^/]+$/u.test(normalized)) return ['job-detail', 'careers'];
  if (normalized === '/privacy') return ['privacy'];
  if (normalized === '/terms') return ['terms'];
  if (normalized === '/cookies') return ['cookies'];
  if (normalized === '/faq') return ['faq'];
  return ['shared'];
}
