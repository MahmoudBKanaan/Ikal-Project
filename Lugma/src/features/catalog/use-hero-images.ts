import { useQuery } from '@tanstack/react-query';
import { getLocale } from '@/shared/i18n';
import { runtime } from '@/shared/config/runtime';
import { loadHeroImages } from './catalog-api';

export function useHeroImages() {
  const locale = getLocale();
  return useQuery({
    queryKey: ['mobile', 'anonymous', runtime.brandCode, 'hero-images', locale],
    queryFn: loadHeroImages,
    staleTime: 30_000,
    refetchOnWindowFocus: true,
  });
}
