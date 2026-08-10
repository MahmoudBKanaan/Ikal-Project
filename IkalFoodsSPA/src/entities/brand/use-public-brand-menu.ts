import {
  preferCachedSuccessOnTransportFailure,
  type CachedAwarePublicResult,
} from '@shared/api/cached-query-result';
import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { getBrandMenu } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { queryOptionsForDomain } from '@shared/api/public-query';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { publicQueryKey } from '@shared/api/query-keys';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useQuery } from '@tanstack/react-query';

import { parsePublicMenuCatalog } from './public-menu-model';

import type { PublicMenuCatalogResponse } from '@shared/api/generated/types.gen';

/**
 * Public menu preview for a brand (P-010). No ordering/cart client state.
 */
export function usePublicBrandMenu(brandCode: string, enabled = true) {
  const locale = useActiveLocale();
  const policy = queryOptionsForDomain('brand-menu');
  const normalized = brandCode.trim();
  const queryKey = publicQueryKey({
    locale,
    domain: 'brand-menu',
    route: 'brand-detail',
    params: { brandCode: normalized, id: normalized, operation: 'getBrandMenu' },
  });

  return useQuery({
    queryKey,
    enabled: enabled && normalized.length > 0,
    staleTime: policy.staleTime,
    gcTime: policy.gcTime,
    retry: policy.retry,
    refetchOnWindowFocus: policy.refetchOnWindowFocus,
    queryFn: async (context) => {
      const started = performance.now();
      recordApiDiagnostic({ operationName: 'getBrandMenu', phase: 'request' });
      try {
        const raw = await getBrandMenu({
          client: publicApiClient,
          path: { brandCode: normalized },
          signal: context.signal,
        });
        const live = interpretPublicClientResult(raw, parsePublicMenuCatalog, {
          requestedLocale: locale,
        });
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'getBrandMenu',
          phase: live.ok ? 'response' : 'error',
          requestId: live.supportIds.requestId,
          status: live.ok ? live.status : (live.status ?? undefined),
        });
        const previous = context.client.getQueryData<
          CachedAwarePublicResult<PublicMenuCatalogResponse>
        >(context.queryKey);
        return preferCachedSuccessOnTransportFailure(live, previous);
      } catch (error) {
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'getBrandMenu',
          phase: 'error',
        });
        throw error;
      }
    },
  });
}
