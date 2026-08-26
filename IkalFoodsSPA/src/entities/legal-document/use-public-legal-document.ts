import {
  preferCachedSuccessOnTransportFailure,
  type CachedAwarePublicResult,
} from '@shared/api/cached-query-result';
import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { getLegalDocument } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { queryOptionsForDomain } from '@shared/api/public-query';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { publicQueryKey } from '@shared/api/query-keys';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useQuery } from '@tanstack/react-query';

import { parsePublicLegalDocument } from './public-legal-model';

import type { PublicLegalDocumentResponse } from '@shared/api/generated/types.gen';
import type { PublicQueryRoute } from '@shared/api/query-keys';

/**
 * Published legal document by frozen type enum (e.g. APPLICANT_PRIVACY_NOTICE).
 */
export function usePublicLegalDocument(
  legalType: NonNullable<PublicLegalDocumentResponse['type']>,
  route: PublicQueryRoute = 'shared',
  enabled = true,
) {
  const locale = useActiveLocale();
  const policy = queryOptionsForDomain('legal');
  const queryKey = publicQueryKey({
    locale,
    domain: 'legal',
    route,
    params: { legalType, id: legalType, operation: 'getLegalDocument' },
  });

  return useQuery({
    enabled,
    queryKey,
    staleTime: policy.staleTime,
    gcTime: policy.gcTime,
    retry: policy.retry,
    refetchOnWindowFocus: policy.refetchOnWindowFocus,
    queryFn: async (context) => {
      const started = performance.now();
      recordApiDiagnostic({ operationName: 'getLegalDocument', phase: 'request' });
      try {
        const raw = await getLegalDocument({
          client: publicApiClient,
          path: { type: legalType },
          signal: context.signal,
        });
        const live = interpretPublicClientResult(raw, parsePublicLegalDocument, {
          requestedLocale: locale,
        });
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'getLegalDocument',
          phase: live.ok ? 'response' : 'error',
          requestId: live.supportIds.requestId,
          status: live.ok ? live.status : (live.status ?? undefined),
        });
        const previous = context.client.getQueryData<
          CachedAwarePublicResult<PublicLegalDocumentResponse>
        >(context.queryKey);
        return preferCachedSuccessOnTransportFailure(live, previous);
      } catch (error) {
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'getLegalDocument',
          phase: 'error',
        });
        throw error;
      }
    },
  });
}
