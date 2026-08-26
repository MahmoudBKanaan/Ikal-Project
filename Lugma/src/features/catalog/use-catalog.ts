import { useQuery } from '@tanstack/react-query';
import { getLocale } from '@/shared/i18n';
import { runtime } from '@/shared/config/runtime';
import { loadCatalog } from './catalog-api';

export const CATALOG_STALE_TIME_MS = 2 * 60_000;

export function catalogQueryOptions(locale: ReturnType<typeof getLocale>) {
  return {
    queryKey: ['mobile', 'anonymous', runtime.brandCode, 'catalog', locale] as const,
    queryFn: loadCatalog,
    staleTime: CATALOG_STALE_TIME_MS,
    refetchOnMount: 'always' as const,
    refetchInterval: CATALOG_STALE_TIME_MS,
    refetchIntervalInBackground: false,
  };
}

export function useCatalog() {
  const locale = getLocale();
  return useQuery(catalogQueryOptions(locale));
}
