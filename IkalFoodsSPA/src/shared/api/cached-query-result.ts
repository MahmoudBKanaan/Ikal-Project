import type { PublicApiResult, PublicApiSuccess } from './public-result';

export type CachedPublicSuccess<T> = PublicApiSuccess<T> & {
  /** True when an offline/network failure was served from the last successful cache entry. */
  servedFromCache: true;
};

export type CachedAwarePublicResult<T> = PublicApiResult<T> | CachedPublicSuccess<T>;

export function isServedFromCache<T>(
  result: CachedAwarePublicResult<T> | undefined,
): result is CachedPublicSuccess<T> {
  return Boolean(result && result.ok && 'servedFromCache' in result && result.servedFromCache);
}

/**
 * If the live result is a transport/offline failure, return the previous successful
 * query data so routes can show approved cached published reads (N-010).
 */
export function preferCachedSuccessOnTransportFailure<T>(
  live: PublicApiResult<T>,
  previous: CachedAwarePublicResult<T> | undefined,
): CachedAwarePublicResult<T> {
  if (live.ok) return live;
  if (
    previous?.ok &&
    (live.failureKind === 'network-offline' || live.failureKind === 'network-error')
  ) {
    return Object.freeze({
      ...previous,
      servedFromCache: true as const,
    });
  }
  return live;
}
