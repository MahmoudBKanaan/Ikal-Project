import { ConsentProvider } from '@features/cookie-consent/ConsentContext';
import { configurePublicApiClient } from '@shared/api/public-client';
import { createPublicQueryClientDefaults } from '@shared/api/public-query';
import { runtimeConfig } from '@shared/config/runtime-config';
import { LocaleDocumentSync } from '@shared/i18n/LocaleDocumentSync';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ReactQueryDevtools } from '@tanstack/react-query-devtools';
import { lazy, Suspense } from 'react';

import type { ComponentType, PropsWithChildren } from 'react';

configurePublicApiClient();

const ApiDiagnosticsPanel: ComponentType | null = import.meta.env.DEV
  ? lazy(async () => {
      const module = await import('@features/api-diagnostics/ApiDiagnosticsPanel');
      return { default: module.ApiDiagnosticsPanel };
    })
  : null;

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
        {runtimeConfig.isDevelopment ? <ReactQueryDevtools initialIsOpen={false} /> : null}
        {ApiDiagnosticsPanel && runtimeConfig.apiDiagnosticsEnabled ? (
          <Suspense fallback={null}>
            <ApiDiagnosticsPanel />
          </Suspense>
        ) : null}
      </ConsentProvider>
    </QueryClientProvider>
  );
}
