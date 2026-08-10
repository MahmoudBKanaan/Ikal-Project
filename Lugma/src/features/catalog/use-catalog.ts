import { useQuery } from '@tanstack/react-query';
import { getLocale } from '@/shared/i18n';
import { runtime } from '@/shared/config/runtime';
import { loadCatalog } from './catalog-api';

export function useCatalog() {
  const locale = getLocale();
  return useQuery({ queryKey: ['mobile', 'anonymous', runtime.brandCode, 'catalog', locale], queryFn: loadCatalog, staleTime: 30_000 });
}
