import { getActiveLocale } from '@shared/i18n/locale';

import {
  cacheDomainForOperation,
  isNeverCacheDomain,
  neverCachePolicy,
  publishedReadCachePolicy,
  type PublicCacheDomain,
  type PublicQueryCachePolicy,
} from './cache-policy';
import { recordApiDiagnostic } from './diagnostics';
import { interpretPublicClientResult, type GeneratedClientFieldsResult } from './public-result';
import {
  publicQueryKey,
  type PublicQueryKey,
  type PublicQueryParams,
  type PublicQueryRoute,
} from './query-keys';

import type { PublicApiResult } from './public-result';
import type { SupportedLocale } from '@shared/i18n/locale';
import type { QueryFunctionContext, UseQueryOptions } from '@tanstack/react-query';

/**
 * React Query helpers for published public reads (L-013–L-016).
 * Mutations and private artifacts must use runPublicWrite — never these helpers.
 */

export type PublicQueryInvoke = (signal: AbortSignal) => Promise<GeneratedClientFieldsResult>;

export function createPublicQueryClientDefaults(): {
  queries: {
    staleTime: number;
    gcTime: number;
    retry: number;
    refetchOnWindowFocus: boolean;
    refetchOnReconnect: boolean;
  };
  mutations: {
    retry: false;
    gcTime: 0;
  };
} {
  const published = publishedReadCachePolicy('page');
  return {
    queries: {
      staleTime: published.staleTime,
      gcTime: published.gcTime,
      retry: 1,
      refetchOnWindowFocus: true,
      refetchOnReconnect: true,
    },
    mutations: {
      retry: false,
      // Never retain mutation results (contact, application, uploads, CAPTCHA).
      gcTime: 0,
    },
  };
}

export function queryOptionsForDomain(
  domain: PublicCacheDomain,
  cacheControlHeader: string | null = null,
): PublicQueryCachePolicy {
  if (isNeverCacheDomain(domain)) return neverCachePolicy(domain);
  return publishedReadCachePolicy(domain, cacheControlHeader);
}

export function buildPublicQueryOptions<TData>(input: {
  locale: SupportedLocale;
  domain: PublicCacheDomain;
  route: PublicQueryRoute;
  params?: PublicQueryParams;
  operationName: string;
  invoke: PublicQueryInvoke;
  parseData: (data: unknown) => TData;
  cacheControlHeader?: string | null;
}): Pick<
  UseQueryOptions<PublicApiResult<TData>, Error, PublicApiResult<TData>, PublicQueryKey>,
  'queryKey' | 'queryFn' | 'staleTime' | 'gcTime' | 'retry' | 'refetchOnWindowFocus'
> {
  if (isNeverCacheDomain(input.domain)) {
    throw new Error(
      `Public query options refuse never-cache domain "${input.domain}". Use runPublicWrite instead.`,
    );
  }

  const domainFromOp = cacheDomainForOperation(input.operationName);
  if (domainFromOp && isNeverCacheDomain(domainFromOp)) {
    throw new Error(`Operation "${input.operationName}" is not cacheable as a public query.`);
  }

  const policy = queryOptionsForDomain(input.domain, input.cacheControlHeader ?? null);
  const queryKey = publicQueryKey({
    locale: input.locale,
    domain: input.domain,
    route: input.route,
    params: { ...input.params, operation: input.operationName },
  });

  return {
    queryKey,
    staleTime: policy.staleTime,
    gcTime: policy.gcTime,
    retry: policy.retry,
    refetchOnWindowFocus: policy.refetchOnWindowFocus,
    queryFn: async (context: QueryFunctionContext<PublicQueryKey>) => {
      const started = performance.now();
      recordApiDiagnostic({
        operationName: input.operationName,
        phase: 'request',
      });

      try {
        const raw = await input.invoke(context.signal);
        const result = interpretPublicClientResult(raw, input.parseData, {
          requestedLocale: input.locale,
        });
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: input.operationName,
          phase: result.ok ? 'response' : 'error',
          requestId: result.supportIds.requestId,
          status: result.ok ? result.status : (result.status ?? undefined),
        });

        // Apply response Cache-Control to the live query cache entry when present.
        if (result.ok && raw.response) {
          const header = raw.response.headers.get('Cache-Control');
          if (header) {
            const next = publishedReadCachePolicy(input.domain, header);
            context.client.setQueryDefaults(queryKey, {
              staleTime: next.staleTime,
              gcTime: next.gcTime,
            });
          }
        }

        return result;
      } catch (error) {
        recordApiDiagnostic({
          durationMs: performance.now() - started,
          operationName: input.operationName,
          phase: 'error',
        });
        throw error;
      }
    },
  };
}

export function activeLocaleOr(
  defaultLocale: SupportedLocale = getActiveLocale(),
): SupportedLocale {
  return defaultLocale;
}
