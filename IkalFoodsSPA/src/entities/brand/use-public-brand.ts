import {
  preferCachedSuccessOnTransportFailure,
  type CachedAwarePublicResult,
} from '@shared/api/cached-query-result';
import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { getBrand } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { queryOptionsForDomain } from '@shared/api/public-query';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { publicQueryKey } from '@shared/api/query-keys';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useQuery } from '@tanstack/react-query';

import { parsePublicBrand } from './public-brand-model';

import type { PublicBrandResponse } from '@shared/api/generated/types.gen';

/**
 * Single public brand by stable public brandCode (P-009).
 */
export function usePublicBrand(brandCode: string) {
  const locale = useActiveLocale();
  const policy = queryOptionsForDomain('brand');
  const normalized = brandCode.trim();
  const queryKey = publicQueryKey({
    locale,
    domain: 'brand',
    route: 'brand-detail',
    params: { brandCode: normalized, id: normalized, operation: 'getBrand' },
  });

  return useQuery({
    queryKey,
    enabled: normalized.length > 0,
    staleTime: policy.staleTime,
    gcTime: policy.gcTime,
    retry: policy.retry,
    refetchOnWindowFocus: policy.refetchOnWindowFocus,
    queryFn: async (context) => {
      const started = performance.now();
      recordApiDiagnostic({ operationName: 'getBrand', phase: 'request' });
      try {
        const raw = await getBrand({
          client: publicApiClient,
          path: { brandCode: normalized },
          signal: context.signal,
        });
        const live = interpretPublicClientResult(raw, parsePublicBrand, {
          requestedLocale: locale,
        });
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'getBrand',
          phase: live.ok ? 'response' : 'error',
          requestId: live.supportIds.requestId,
          status: live.ok ? live.status : (live.status ?? undefined),
        });
        const previous = context.client.getQueryData<
          CachedAwarePublicResult<PublicBrandResponse>
        >(context.queryKey);
        return preferCachedSuccessOnTransportFailure(live, previous);
      } catch (error) {
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'getBrand',
          phase: 'error',
        });
        throw error;
      }
    },
  });
}
