import {
  preferCachedSuccessOnTransportFailure,
  type CachedAwarePublicResult,
} from '@shared/api/cached-query-result';
import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { get } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { queryOptionsForDomain } from '@shared/api/public-query';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { publicQueryKey } from '@shared/api/query-keys';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useQuery } from '@tanstack/react-query';

import { parsePublicJob } from './public-job-model';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';

/**
 * Single public job by id (Q-009).
 * Missing / closed / unpublished map to generic not-found at the API.
 */
export function usePublicJob(jobId: string) {
  const locale = useActiveLocale();
  const policy = queryOptionsForDomain('job');
  const normalized = jobId.trim();
  const queryKey = publicQueryKey({
    locale,
    domain: 'job',
    route: 'job-detail',
    params: { jobId: normalized, id: normalized, operation: 'get' },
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
      recordApiDiagnostic({ operationName: 'get', phase: 'request' });
      try {
        const raw = await get({
          client: publicApiClient,
          path: { id: normalized },
          signal: context.signal,
        });
        const live = interpretPublicClientResult(raw, parsePublicJob, {
          requestedLocale: locale,
        });
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'get',
          phase: live.ok ? 'response' : 'error',
          requestId: live.supportIds.requestId,
          status: live.ok ? live.status : (live.status ?? undefined),
        });
        const previous = context.client.getQueryData<
          CachedAwarePublicResult<PublicJobResponse>
        >(context.queryKey);
        return preferCachedSuccessOnTransportFailure(live, previous);
      } catch (error) {
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'get',
          phase: 'error',
        });
        throw error;
      }
    },
  });
}
