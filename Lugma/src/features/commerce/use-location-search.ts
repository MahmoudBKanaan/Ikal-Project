import { useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { getLocale } from '@/shared/i18n';
import {
  searchCities,
  searchNeighborhoods,
  type LocationRecord,
} from './commerce-api';

const DEBOUNCE_MS = 250;

export const locationCitiesQueryKey = (
  locale: string,
  query: string,
) => ['mobile', 'public', 'locations', 'cities', locale, query] as const;

export const locationNeighborhoodsQueryKey = (
  locale: string,
  cityId: string,
  query: string,
) =>
  [
    'mobile',
    'public',
    'locations',
    'neighborhoods',
    locale,
    cityId,
    query,
  ] as const;

function useDebouncedValue(value: string, delay: number) {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delay);
    return () => clearTimeout(timer);
  }, [value, delay]);
  return debounced;
}

export function useLocationSearch(cityId?: string) {
  const locale = getLocale();
  const [cityQuery, setCityQuery] = useState('');
  const [neighborhoodQuery, setNeighborhoodQuery] = useState('');
  const debouncedCityQuery = useDebouncedValue(cityQuery, DEBOUNCE_MS);
  const debouncedNeighborhoodQuery = useDebouncedValue(
    neighborhoodQuery,
    DEBOUNCE_MS,
  );

  const citiesQuery = useQuery({
    queryKey: locationCitiesQueryKey(locale, debouncedCityQuery.trim()),
    queryFn: () => searchCities(debouncedCityQuery),
    retry: false,
    staleTime: 15_000,
  });

  const neighborhoodsQuery = useQuery({
    queryKey: locationNeighborhoodsQueryKey(
      locale,
      cityId ?? '',
      debouncedNeighborhoodQuery.trim(),
    ),
    queryFn: () => searchNeighborhoods(cityId ?? '', debouncedNeighborhoodQuery),
    enabled: Boolean(cityId),
    retry: false,
    staleTime: 15_000,
  });

  return {
    cityQuery,
    setCityQuery,
    neighborhoodQuery,
    setNeighborhoodQuery,
    cities: cityResults(citiesQuery),
    neighborhoods: cityId ? cityResults(neighborhoodsQuery) : [],
    cityLoading: citiesQuery.isFetching,
    neighborhoodLoading: Boolean(cityId) && neighborhoodsQuery.isFetching,
    cityError:
      citiesQuery.isError && !citiesQuery.isFetching
        ? 'unavailable'
        : undefined,
    neighborhoodError:
      Boolean(cityId) &&
      neighborhoodsQuery.isError &&
      !neighborhoodsQuery.isFetching
        ? 'unavailable'
        : undefined,
    retryCities: () => {
      void citiesQuery.refetch();
    },
    retryNeighborhoods: () => {
      void neighborhoodsQuery.refetch();
    },
  };
}

function cityResults(query: {
  isError: boolean;
  data?: { content?: LocationRecord[] };
}): LocationRecord[] {
  if (query.isError) return [];
  return query.data?.content ?? [];
}
