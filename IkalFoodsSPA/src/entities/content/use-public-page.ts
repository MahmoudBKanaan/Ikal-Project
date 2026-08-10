import {
  preferCachedSuccessOnTransportFailure,
  type CachedAwarePublicResult,
} from '@shared/api/cached-query-result';
import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { getPage } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { queryOptionsForDomain } from '@shared/api/public-query';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { publicQueryKey } from '@shared/api/query-keys';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useQuery } from '@tanstack/react-query';

import { parsePublicPage } from './public-page-model';

import type { PublicPageResponse } from '@shared/api/generated/types.gen';
import type { PublicQueryRoute } from '@shared/api/query-keys';

export function usePublicPage(slug: string, route: PublicQueryRoute) {
  const locale = useActiveLocale();
  const policy = queryOptionsForDomain('page');
  const queryKey = publicQueryKey({
    locale,
    domain: 'page',
    route,
    params: { slug, operation: 'getPage' },
  });

  return useQuery({
    queryKey,
    staleTime: policy.staleTime,
    gcTime: policy.gcTime,
    retry: policy.retry,
    refetchOnWindowFocus: policy.refetchOnWindowFocus,
    queryFn: async (context) => {
      const started = performance.now();
      recordApiDiagnostic({ operationName: 'getPage', phase: 'request' });
      try {
        const raw = await getPage({
          client: publicApiClient,
          path: { slug },
          signal: context.signal,
        });
        const live = interpretPublicClientResult(raw, parsePublicPage, {
          requestedLocale: locale,
        });
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'getPage',
          phase: live.ok ? 'response' : 'error',
          requestId: live.supportIds.requestId,
          status: live.ok ? live.status : (live.status ?? undefined),
        });
        const previous = context.client.getQueryData<CachedAwarePublicResult<PublicPageResponse>>(
          context.queryKey,
        );
        return preferCachedSuccessOnTransportFailure(live, previous);
      } catch (error) {
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'getPage',
          phase: 'error',
        });
        throw error;
      }
    },
  });
}

export type PublicPageQueryResult = CachedAwarePublicResult<PublicPageResponse>;
