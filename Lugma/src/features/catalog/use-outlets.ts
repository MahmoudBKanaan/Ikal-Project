import { useQuery } from '@tanstack/react-query';
import { getLocale } from '@/shared/i18n';
import { runtime } from '@/shared/config/runtime';
import { loadOutlets } from './outlet-api';

export function useOutlets() {
  const locale = getLocale();
  return useQuery({
    queryKey: ['mobile', 'anonymous', runtime.brandCode, 'outlets', locale],
    queryFn: loadOutlets,
    staleTime: 30_000,
  });
}
