import { ConsentProvider } from '@features/cookie-consent/ConsentContext';
import { configurePublicApiClient } from '@shared/api/public-client';
import { createPublicQueryClientDefaults } from '@shared/api/public-query';
import { LocaleDocumentSync } from '@shared/i18n/LocaleDocumentSync';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

import type { PropsWithChildren } from 'react';

configurePublicApiClient();

const queryClient = new QueryClient({
  defaultOptions: createPublicQueryClientDefaults(),
});

export function AppProviders({ children }: PropsWithChildren) {
  return (
    <QueryClientProvider client={queryClient}>
      <ConsentProvider>
        <LocaleDocumentSync />
        {/* QueryLifecycleManager mounts under the router tree (RootShell) so useRouterState is valid. */}
        {children}
      </ConsentProvider>
    </QueryClientProvider>
  );
}
