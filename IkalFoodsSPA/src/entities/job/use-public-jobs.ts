import {
  preferCachedSuccessOnTransportFailure,
  type CachedAwarePublicResult,
} from '@shared/api/cached-query-result';
import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { list1 as listPublicJobs } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { queryOptionsForDomain } from '@shared/api/public-query';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { publicQueryKey } from '@shared/api/query-keys';
import { useActiveLocale } from '@shared/i18n/use-active-locale';
import { useQuery } from '@tanstack/react-query';

import { serializeJobsListQuery, type CareersListSearch } from './jobs-query';
import { parsePublicJobList } from './public-job-model';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';

/**
 * Active published jobs list (Q-001).
 * Server params: only OpenAPI-supported `query` (Q-002 / M-010).
 */
export function usePublicJobs(search: CareersListSearch = {}) {
  const locale = useActiveLocale();
  const policy = queryOptionsForDomain('job-list');
  const apiQuery = serializeJobsListQuery(search);
  const queryKey = publicQueryKey({
    locale,
    domain: 'job-list',
    route: 'careers',
    params: {
      query: apiQuery.query,
      operation: 'list',
    },
  });

  return useQuery({
    queryKey,
    staleTime: policy.staleTime,
    gcTime: policy.gcTime,
    retry: policy.retry,
    refetchOnWindowFocus: policy.refetchOnWindowFocus,
    queryFn: async (context) => {
      const started = performance.now();
      recordApiDiagnostic({ operationName: 'list', phase: 'request' });
      try {
        const raw = await listPublicJobs({
          client: publicApiClient,
          query: apiQuery,
          signal: context.signal,
        });
        const live = interpretPublicClientResult(raw, parsePublicJobList, {
          requestedLocale: locale,
        });
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'list',
          phase: live.ok ? 'response' : 'error',
          requestId: live.supportIds.requestId,
          status: live.ok ? live.status : (live.status ?? undefined),
        });
        const previous = context.client.getQueryData<CachedAwarePublicResult<PublicJobResponse[]>>(
          context.queryKey,
        );
        return preferCachedSuccessOnTransportFailure(live, previous);
      } catch (error) {
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: 'list',
          phase: 'error',
        });
        throw error;
      }
    },
  });
}
