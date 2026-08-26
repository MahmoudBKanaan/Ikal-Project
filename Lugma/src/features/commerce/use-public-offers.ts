import { useQuery } from '@tanstack/react-query';
import { loadPublicOffers } from './commerce-api';

export const publicOffersQueryKey = ['mobile', 'public-offers', 'all'] as const;

export function usePublicOffers() {
  return useQuery({
    queryKey: publicOffersQueryKey,
    queryFn: () => loadPublicOffers(),
    staleTime: 60_000,
  });
}
