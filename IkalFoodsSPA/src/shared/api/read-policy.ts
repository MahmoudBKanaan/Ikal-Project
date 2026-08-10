import { resolveOfflineOperation } from './offline';
import { publicRateLimitRegistry } from './rate-limit';

import type { PublicApiFailure, PublicApiResult } from './public-result';

/**
 * Public read policy (L-012): offline reads use cache only; network reads proceed when online.
 * Rate-limited GETs honor Retry-After when the registry was populated by a prior 429.
 */

export type PublicReadOptions<T> = Readonly<{
  operationKey: string;
  /** Perform the network read when allowed. */
  invoke: () => Promise<PublicApiResult<T>>;
  /** Optional cached value when offline or when network is blocked. */
  readCache?: () => T | undefined;
  onlineProbe?: () => boolean;
  rateLimitRegistry?: typeof publicRateLimitRegistry;
  now?: () => number;
}>;

export type PublicReadOutcome<T> =
  | PublicApiResult<T>
  | Readonly<{
      ok: true;
      data: T;
      fromCache: true;
      status: 200;
      meta: null;
      supportIds: Readonly<Record<string, never>>;
    }>;

function offlineFailure(): PublicApiFailure {
  return Object.freeze({
    ok: false,
    failureKind: 'network-offline',
    status: null,
    error: null,
    meta: null,
    retryAfterSeconds: null,
    supportIds: Object.freeze({}),
    privateStateCleared: false,
  });
}

function rateLimitedFailure(retryAfterSeconds: number | null): PublicApiFailure {
  return Object.freeze({
    ok: false,
    failureKind: 'rate-limited',
    status: 429,
    error: null,
    meta: null,
    retryAfterSeconds,
    supportIds: Object.freeze({}),
    privateStateCleared: false,
  });
}

export async function runPublicRead<T>(
  options: PublicReadOptions<T>,
): Promise<PublicReadOutcome<T>> {
  const registry = options.rateLimitRegistry ?? publicRateLimitRegistry;
  const now = options.now?.() ?? Date.now();
  const offline = resolveOfflineOperation('read', options.onlineProbe);

  if (!offline.online) {
    const cached = options.readCache?.();
    if (cached !== undefined && offline.allowCachedRead) {
      return Object.freeze({
        ok: true,
        data: cached,
        fromCache: true,
        status: 200 as const,
        meta: null,
        supportIds: Object.freeze({}),
      });
    }
    return offlineFailure();
  }

  if (registry.isBlocked(options.operationKey, now)) {
    const cached = options.readCache?.();
    if (cached !== undefined) {
      return Object.freeze({
        ok: true,
        data: cached,
        fromCache: true,
        status: 200 as const,
        meta: null,
        supportIds: Object.freeze({}),
      });
    }
    return rateLimitedFailure(registry.remainingSeconds(options.operationKey, now));
  }

  const result = await options.invoke();
  if (!result.ok && result.failureKind === 'rate-limited') {
    registry.block(options.operationKey, result.retryAfterSeconds, options.now?.() ?? Date.now());
  }
  return result;
}
