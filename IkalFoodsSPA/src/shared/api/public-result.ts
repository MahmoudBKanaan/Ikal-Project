import {
  ApiEnvelopeError,
  normalizeApiEnvelope,
  type NormalizedApiError,
  type NormalizedApiMeta,
} from './envelope';
import {
  isUnexpectedAuthFailure,
  mapPublicFailureKind,
  type PublicFailureKind,
} from './error-mapping';
import { clearAccidentalPrivateClientState } from './private-client-state';
import { readSafeRequestId } from './request-ids';

import type { SupportedLocale } from '@shared/i18n/locale';

export type SafeSupportIds = Readonly<{
  requestId?: string;
  correlationId?: string;
}>;

export type PublicApiSuccess<T> = Readonly<{
  ok: true;
  data: T;
  meta: NormalizedApiMeta;
  status: number;
  supportIds: SafeSupportIds;
}>;

export type PublicApiFailure = Readonly<{
  ok: false;
  failureKind: PublicFailureKind;
  status: number | null;
  error: NormalizedApiError | null;
  meta: NormalizedApiMeta | null;
  retryAfterSeconds: number | null;
  supportIds: SafeSupportIds;
  /** True when 401/403 handling cleared accidental private client state. */
  privateStateCleared: boolean;
}>;

export type PublicApiResult<T> = PublicApiSuccess<T> | PublicApiFailure;

export type GeneratedClientFieldsResult = Readonly<{
  data?: unknown;
  error?: unknown;
  request?: Request;
  response?: Response;
}>;

function parseRetryAfterSeconds(response: Response | undefined): number | null {
  if (!response) return null;
  const raw = response.headers.get('Retry-After');
  if (!raw) return null;
  const asInteger = Number.parseInt(raw, 10);
  if (Number.isFinite(asInteger) && asInteger >= 0) return asInteger;
  const asDate = Date.parse(raw);
  if (Number.isNaN(asDate)) return null;
  return Math.max(0, Math.ceil((asDate - Date.now()) / 1000));
}

function readSupportIds(
  response: Response | undefined,
  meta: NormalizedApiMeta | null,
  request: Request | undefined,
): SafeSupportIds {
  const headerRequestId = response?.headers.get('X-Request-Id') ?? undefined;
  const headerCorrelationId = response?.headers.get('X-Correlation-Id') ?? undefined;
  const requestHeaderCorrelationId = request?.headers.get('X-Correlation-Id') ?? undefined;
  const requestId = readSafeRequestId(meta?.requestId, headerRequestId);
  const correlationId = readSafeRequestId(headerCorrelationId, requestHeaderCorrelationId);
  return Object.freeze({
    ...(requestId ? { requestId } : {}),
    ...(correlationId ? { correlationId } : {}),
  });
}

function emptyMeta(requestedLocale: SupportedLocale): NormalizedApiMeta {
  return Object.freeze({
    requestId: undefined,
    timestamp: undefined,
    locale: requestedLocale,
    direction: requestedLocale === 'ar' ? 'rtl' : 'ltr',
  });
}

function failure(input: {
  failureKind: PublicFailureKind;
  status: number | null;
  error: NormalizedApiError | null;
  meta: NormalizedApiMeta | null;
  retryAfterSeconds: number | null;
  supportIds: SafeSupportIds;
  privateStateCleared: boolean;
}): PublicApiFailure {
  return Object.freeze({
    ok: false,
    failureKind: input.failureKind,
    status: input.status,
    error: input.error,
    meta: input.meta,
    retryAfterSeconds: input.retryAfterSeconds,
    supportIds: input.supportIds,
    privateStateCleared: input.privateStateCleared,
  });
}

function maybeClearPrivateState(kind: PublicFailureKind): boolean {
  if (!isUnexpectedAuthFailure(kind) && kind !== 'permission-denied') {
    return false;
  }
  clearAccidentalPrivateClientState();
  return true;
}

function isBrowserOffline(): boolean {
  return typeof navigator !== 'undefined' && !navigator.onLine;
}

function isNetworkTransportError(error: unknown): boolean {
  return isBrowserOffline() || error instanceof TypeError;
}

/**
 * Interprets a generated-client fields-style result into a route-safe public result.
 * This is the only interpretation path routes/features should use for JSON public APIs.
 */
export function interpretPublicClientResult<T>(
  result: GeneratedClientFieldsResult,
  parseData: (data: unknown) => T,
  options: Readonly<{ requestedLocale: SupportedLocale }> ,
): PublicApiResult<T> {
  const { requestedLocale } = options;
  const response = result.response;
  const status = response?.status ?? null;
  const headerRequestId = response?.headers.get('X-Request-Id') ?? undefined;
  const retryAfterSeconds = parseRetryAfterSeconds(response);

  // Generated client places parsed non-2xx JSON on `error` and 2xx JSON on `data`.
  const candidateBody = result.data ?? result.error;

  if (candidateBody !== undefined && candidateBody !== null && typeof candidateBody === 'object') {
    try {
      const envelope = normalizeApiEnvelope(candidateBody, parseData, {
        requestedLocale,
        headerRequestId,
      });
      const supportIds = readSupportIds(response, envelope.meta, result.request);

      if (envelope.success) {
        if (status !== null && status >= 400) {
          // Rare: HTTP error with a success-shaped body — treat as contract error.
          const kind = mapPublicFailureKind({ status, error: null });
          return failure({
            failureKind: kind,
            status,
            error: null,
            meta: envelope.meta,
            retryAfterSeconds,
            supportIds,
            privateStateCleared: maybeClearPrivateState(kind),
          });
        }
        return Object.freeze({
          ok: true,
          data: envelope.data,
          meta: envelope.meta,
          status: status ?? 200,
          supportIds,
        });
      }

      const kind = mapPublicFailureKind({ status, error: envelope.error });
      return failure({
        failureKind: kind,
        status,
        error: envelope.error,
        meta: envelope.meta,
        retryAfterSeconds,
        supportIds,
        privateStateCleared: maybeClearPrivateState(kind),
      });
    } catch (error) {
      if (!(error instanceof ApiEnvelopeError)) throw error;
      // Fall through to transport/status mapping when body is not a valid envelope.
    }
  }

  if (!response) {
    const kind =
      isBrowserOffline() || isNetworkTransportError(result.error)
        ? 'network-offline'
        : 'network-error';
    return failure({
      failureKind: kind,
      status: null,
      error: null,
      meta: emptyMeta(requestedLocale),
      retryAfterSeconds: null,
      supportIds: readSupportIds(undefined, null, result.request),
      privateStateCleared: false,
    });
  }

  const kind = mapPublicFailureKind({ status, error: null });
  return failure({
    failureKind: kind,
    status,
    error: null,
    meta: emptyMeta(requestedLocale),
    retryAfterSeconds,
    supportIds: readSupportIds(response, null, result.request),
    privateStateCleared: maybeClearPrivateState(kind),
  });
}
