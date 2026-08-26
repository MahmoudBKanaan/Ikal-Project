import { PersistQueryClientProvider } from '@tanstack/react-query-persist-client';
import type { PropsWithChildren } from 'react';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import {
  CATALOG_CACHE_MAX_AGE,
  catalogPersister,
  isPersistableCatalogQuery,
  queryClient,
} from '@/shared/api/query';
import { ConnectivityProvider } from '@/shared/connectivity/ConnectivityProvider';

export function AppProviders({ children }: PropsWithChildren) {
  return (
    <SafeAreaProvider>
      <PersistQueryClientProvider
        client={queryClient}
        persistOptions={{
          persister: catalogPersister,
          maxAge: CATALOG_CACHE_MAX_AGE,
          buster: 'luqma-catalog-v1',
          dehydrateOptions: {
            shouldDehydrateQuery: (query) =>
              query.state.status === 'success' &&
              isPersistableCatalogQuery(query.queryKey),
          },
        }}
      >
        <ConnectivityProvider>{children}</ConnectivityProvider>
      </PersistQueryClientProvider>
    </SafeAreaProvider>
  );
}
