import {
  preferCachedSuccessOnTransportFailure,
  type CachedAwarePublicResult,
} from '@shared/api/cached-query-result';
import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { listBrands } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { queryOptionsForDomain } from '@shared/api/public-query';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { publicQueryKey } from '@shared/api/query-keys';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useQuery } from '@tanstack/react-query';

import { parsePublicBrandList } from './public-brand-model';

import type { PublicBrandResponse } from '@shared/api/generated/types.gen';
import type { PublicQueryRoute } from '@shared/api/query-keys';

/**
 * Active public brands. `route` scopes the query key for navigation cancellation
 * (home portfolio uses `home`; brands list uses `brands`).
 */
export function usePublicBrands(route: PublicQueryRoute = 'brands') {
  const locale = useActiveLocale();
  const policy = queryOptionsForDomain('brand');
  const queryKey = publicQueryKey({
    locale,
    domain: 'brand',
    route,
    params: { operation: 'listBrands' },
  });

  return useQuery({
    queryKey,
    staleTime: policy.staleTime,
    gcTime: policy.gcTime,
    retry: policy.retry,
    refetchOnWindowFocus: policy.refetchOnWindowFocus,
    queryFn: async (context) => {
      const started = performance.now();
      recordApiDiagnostic({ operationName: 'listBrands', phase: 'request' });
      try {
        const raw = await listBrands({
          client: publicApiClient,
          signal: context.signal,
        });
        const live = interpretPublicClientResult(raw, parsePublicBrandList, {
          requestedLocale: locale,
        });
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'listBrands',
          phase: live.ok ? 'response' : 'error',
          requestId: live.supportIds.requestId,
          status: live.ok ? live.status : (live.status ?? undefined),
        });
        const previous = context.client.getQueryData<
          CachedAwarePublicResult<PublicBrandResponse[]>
        >(context.queryKey);
        return preferCachedSuccessOnTransportFailure(live, previous);
      } catch (error) {
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'listBrands',
          phase: 'error',
        });
        throw error;
      }
    },
  });
}

export type PublicBrandsQueryResult = CachedAwarePublicResult<PublicBrandResponse[]>;
