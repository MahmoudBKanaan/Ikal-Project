import {
  mapPublicFailureKind,
  shouldSuppressRetry,
  type PublicFailureKind,
} from './error-mapping';
import { resolveOfflineOperation } from './offline';
import { publicRateLimitRegistry } from './rate-limit';

import type { PublicApiFailure, PublicApiResult } from './public-result';

/**
 * Public write safety (L-011, L-012):
 * - No automatic write retries on 5xx/adapter/network failures (prevents duplicate submissions).
 * - In-flight mutations with the same operation key are coalesced.
 * - Offline and active rate-limit windows block new writes.
 */

const inFlightWrites = new Map<string, Promise<PublicApiResult<unknown>>>();

export type WriteBlockedFailure = PublicApiFailure & {
  readonly ok: false;
};

function writeFailure(
  failureKind: PublicFailureKind,
  extras: Partial<Omit<PublicApiFailure, 'ok' | 'failureKind'>> = {},
): WriteBlockedFailure {
  return Object.freeze({
    ok: false,
    failureKind,
    status: extras.status ?? null,
    error: extras.error ?? null,
    meta: extras.meta ?? null,
    retryAfterSeconds: extras.retryAfterSeconds ?? null,
    supportIds: extras.supportIds ?? Object.freeze({}),
    privateStateCleared: extras.privateStateCleared ?? false,
  });
}

/** Public writes never auto-retry; user must explicitly resubmit. */
export function allowsAutomaticWriteRetry(failureKind: PublicFailureKind): boolean {
  if (shouldSuppressRetry(failureKind)) return false;
  // 5xx, network, contract, conflict all require explicit user action after recovery UX.
  return false;
}

export function isRetryableServerOrAdapterFailure(kind: PublicFailureKind): boolean {
  return kind === 'server-error' || kind === 'network-error' || kind === 'contract-error';
}

/**
 * After a failed write, decide UI recovery without replaying the mutation.
 */
export function planWriteFailureRecovery(
  failure: Pick<PublicApiFailure, 'failureKind' | 'retryAfterSeconds'>,
): Readonly<{
  automaticRetry: false;
  preserveSafeDraft: boolean;
  disableSubmit: boolean;
  waitSeconds: number | null;
  showRetryAction: boolean;
}> {
  const kind = failure.failureKind;
  const rateLimited = kind === 'rate-limited';
  const offline = kind === 'network-offline';
  const serverOrAdapter = isRetryableServerOrAdapterFailure(kind);

  return Object.freeze({
    automaticRetry: false,
    preserveSafeDraft: kind !== 'unexpected-auth',
    disableSubmit: rateLimited || offline,
    waitSeconds: rateLimited ? failure.retryAfterSeconds : null,
    showRetryAction: serverOrAdapter || offline || rateLimited || kind === 'conflict',
  });
}

export type PublicWriteOptions<T> = Readonly<{
  /** Stable key for coalescing and rate-limit tracking (e.g. `contact.submit`). */
  operationKey: string;
  invoke: () => Promise<PublicApiResult<T>>;
  onlineProbe?: () => boolean;
  rateLimitRegistry?: typeof publicRateLimitRegistry;
  now?: () => number;
}>;

/**
 * Executes a public write with offline, rate-limit, and duplicate-submit guards.
 */
export async function runPublicWrite<T>(options: PublicWriteOptions<T>): Promise<PublicApiResult<T>> {
  const registry = options.rateLimitRegistry ?? publicRateLimitRegistry;
  const now = options.now?.() ?? Date.now();
  const offline = resolveOfflineOperation('write', options.onlineProbe);

  if (!offline.allowWrite) {
    return writeFailure('network-offline');
  }

  if (registry.isBlocked(options.operationKey, now)) {
    return writeFailure('rate-limited', {
      status: 429,
      retryAfterSeconds: registry.remainingSeconds(options.operationKey, now),
    });
  }

  const existing = inFlightWrites.get(options.operationKey);
  if (existing) {
    return existing as Promise<PublicApiResult<T>>;
  }

  const pending = options.invoke().then((result) => {
    if (!result.ok) {
      if (result.failureKind === 'rate-limited') {
        registry.block(options.operationKey, result.retryAfterSeconds, options.now?.() ?? Date.now());
      }
      // Never auto-retry: surface recovery plan only.
      void planWriteFailureRecovery(result);
    }
    return result;
  });

  const tracked = pending as Promise<PublicApiResult<unknown>>;
  inFlightWrites.set(options.operationKey, tracked);
  try {
    return await pending;
  } finally {
    if (inFlightWrites.get(options.operationKey) === tracked) {
      inFlightWrites.delete(options.operationKey);
    }
  }
}

/** Test helper: clears coalescing map between cases. */
export function resetPublicWriteCoalescing(): void {
  inFlightWrites.clear();
}

export function classifyWriteFailureKind(
  status: number | null,
  code?: string,
): PublicFailureKind {
  return mapPublicFailureKind({
    status,
    error: code ? { code } : null,
  });
}
