import { QueryClient } from '@tanstack/react-query';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { createAsyncStoragePersister } from '@tanstack/query-async-storage-persister';
import type { AppLocale } from '@/shared/i18n';

export const CATALOG_CACHE_MAX_AGE = 24 * 60 * 60_000;
export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      gcTime: CATALOG_CACHE_MAX_AGE,
      retry: (count, error) =>
        count < 1 &&
        !['UNAUTHORIZED', 'FORBIDDEN', 'NOT_FOUND', 'VALIDATION'].includes(
          'code' in error ? String(error.code) : '',
        ),
    },
    mutations: {
      retry: false,
      // Customer writes must fail immediately through apiRequest while offline.
      // TanStack's default "online" mode would pause and replay them later,
      // which is unsafe for orders, payments, and other authoritative writes.
      networkMode: 'always',
    },
  },
});
export const catalogPersister = createAsyncStoragePersister({
  storage: AsyncStorage,
  key: 'LUQMA_PUBLIC_CATALOG_QUERY_CACHE_V1',
});
export const isPersistableCatalogQuery = (queryKey: readonly unknown[]) =>
  queryKey[0] === 'mobile' &&
  queryKey[1] === 'anonymous' &&
  queryKey[3] === 'catalog';
export interface QueryScope {
  userId?: string;
  brandCode: string;
  outletId?: string;
  channel?: string;
  locale: AppLocale;
}
export const queryKey = (
  scope: QueryScope,
  feature: string,
  ...parts: readonly unknown[]
) =>
  [
    'mobile',
    scope.userId ?? 'anonymous',
    scope.brandCode,
    scope.outletId ?? 'none',
    scope.channel ?? 'none',
    scope.locale,
    feature,
    ...parts,
  ] as const;
export async function clearPrivateQueries(): Promise<void> {
  await queryClient.cancelQueries();
  queryClient.removeQueries({
    predicate: (query) => query.queryKey[1] !== 'anonymous',
  });
}
