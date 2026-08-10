import { client as generatedClient } from '@shared/api/generated/client.gen';
import { runtimeConfig } from '@shared/config/runtime-config';
import { getActiveLocale, normalizeLocale } from '@shared/i18n/locale';
import { readBackendLocaleMetadata } from '@shared/i18n/locale-metadata';

import { resolvePublicApiBaseUrl } from './base-url';
import { recordApiDiagnostic } from './diagnostics';
import { interpretPublicClientResult, type GeneratedClientFieldsResult } from './public-result';
import { createCorrelationId, createRequestId } from './request-ids';

import type { PublicApiResult } from './public-result';
import type { SupportedLocale } from '@shared/i18n/locale';
import type { SafeLocaleMetadata } from '@shared/i18n/locale-metadata';

const responseLocaleMetadata = new WeakMap<Response, SafeLocaleMetadata>();
let configured = false;

/**
 * Attaches locale and tracing headers required for every public API request.
 * Overwrites stale Accept-Language so callers cannot pin an inconsistent locale.
 */
export function attachPublicRequestHeaders(
  request: Request,
  options: Readonly<{
    locale?: SupportedLocale;
    requestId?: string;
    correlationId?: string;
  }> = {},
): Request {
  const headers = new Headers(request.headers);
  headers.set('Accept-Language', options.locale ?? getActiveLocale());
  headers.set('X-Request-Id', options.requestId ?? createRequestId());
  headers.set('X-Correlation-Id', options.correlationId ?? createCorrelationId());
  if (!headers.has('Accept')) {
    headers.set('Accept', 'application/json');
  }
  return new Request(request, { headers });
}

/** @deprecated Use attachPublicRequestHeaders — retained for call-site migration. */
export function addLocaleHeader(request: Request): Request {
  return attachPublicRequestHeaders(request);
}

async function captureLocaleMetadata(response: Response, request: Request): Promise<void> {
  const contentType = response.headers.get('Content-Type') ?? '';
  if (!contentType.toLowerCase().includes('application/json')) return;

  const requestedLocale =
    normalizeLocale(request.headers.get('Accept-Language')) ?? getActiveLocale();
  try {
    const envelope: unknown = await response.clone().json();
    responseLocaleMetadata.set(response, readBackendLocaleMetadata(envelope, requestedLocale));
  } catch {
    responseLocaleMetadata.set(response, readBackendLocaleMetadata(undefined, requestedLocale));
  }
}

export function getResponseLocaleMetadata(response: Response): SafeLocaleMetadata {
  return (
    responseLocaleMetadata.get(response) ?? readBackendLocaleMetadata(undefined, getActiveLocale())
  );
}

/**
 * Configures the generated OpenAPI client as the sole low-level public transport.
 * Routes and features must not construct alternate fetch clients for business APIs.
 */
export function configurePublicApiClient(): void {
  if (configured) return;
  configured = true;

  generatedClient.setConfig({
    baseUrl: resolvePublicApiBaseUrl(runtimeConfig.apiBaseUrl),
    credentials: 'omit',
    throwOnError: false,
  });

  generatedClient.interceptors.request.use((request) => attachPublicRequestHeaders(request));
  generatedClient.interceptors.response.use(async (response, request) => {
    await captureLocaleMetadata(response, request);
    return response;
  });
}

configurePublicApiClient();

/** Configured generated client singleton — only low-level API transport for public routes. */
export const publicApiClient = generatedClient;

export type PublicOperationInvoke = () => Promise<GeneratedClientFieldsResult>;

/**
 * Runs a generated SDK operation through the configured transport and returns a
 * normalized public result. Prefer this over reading raw SDK fields in routes/features.
 * Records safe diagnostics only (operation name, status, request id) — never bodies/PII (L-017).
 */
export async function runPublicOperation<T>(
  invoke: PublicOperationInvoke,
  parseData: (data: unknown) => T,
  options: Readonly<{
    requestedLocale?: SupportedLocale;
    operationName?: string;
  }> = {},
): Promise<PublicApiResult<T>> {
  configurePublicApiClient();
  const requestedLocale = options.requestedLocale ?? getActiveLocale();
  const operationName = options.operationName;
  const started = performance.now();

  if (operationName) {
    recordApiDiagnostic({ operationName, phase: 'request' });
  }

  try {
    const raw = await invoke();
    const result = interpretPublicClientResult(raw, parseData, { requestedLocale });
    if (operationName) {
      recordApiDiagnostic({
        durationMs: performance.now() - started,
        operationName,
        phase: result.ok ? 'response' : 'error',
        requestId: result.supportIds.requestId,
        status: result.ok ? result.status : (result.status ?? undefined),
      });
    }
    return result;
  } catch (error) {
    if (operationName) {
      recordApiDiagnostic({
        durationMs: performance.now() - started,
        operationName,
        phase: 'error',
      });
    }
    return interpretPublicClientResult({ error }, parseData, { requestedLocale });
  }
}

export { resolvePublicApiBaseUrl } from './base-url';
export {
  STABLE_PUBLIC_ERROR_CODES,
  isConflictFailure,
  isGenericUnavailableFailure,
  isOfflineFailure,
  isRateLimitedFailure,
  isServerOrAdapterFailure,
  isUnexpectedAuthFailure,
  isValidationFailure,
  mapHttpStatusToFailureKind,
  mapPublicFailureKind,
  mapStableErrorCodeToFailureKind,
  shouldSuppressRetry,
} from './error-mapping';
export type { PublicFailureKind, StablePublicErrorCode } from './error-mapping';
export {
  ApiEnvelopeError,
  normalizeApiEnvelope,
} from './envelope';
export type {
  NormalizedApiError,
  NormalizedApiMeta,
  NormalizedEnvelope,
  NormalizedFieldError,
} from './envelope';
export type {
  PublicApiFailure,
  PublicApiResult,
  PublicApiSuccess,
  SafeSupportIds,
} from './public-result';
export { interpretPublicClientResult } from './public-result';
export { clearAccidentalPrivateClientState } from './private-client-state';
export {
  handleConflictWithRefetch,
  preserveSafeDraftInput,
  DEFAULT_UNSAFE_DRAFT_FIELDS,
} from './conflict-policy';
export type { ConflictRecoveryPlan } from './conflict-policy';
export {
  bindFormValidationErrors,
  bindValidationFromFailure,
  toReactHookFormErrors,
} from './form-errors';
export type {
  BoundBusinessError,
  BoundFieldError,
  FormValidationBinding,
} from './form-errors';
export {
  isPublicClientOffline,
  resolveOfflineOperation,
  subscribeToOnlineStatus,
} from './offline';
export type { OfflineOperationDecision, PublicOperationClass } from './offline';
export {
  parseRetryAfterMs,
  parseRetryAfterSeconds,
  publicRateLimitRegistry,
  PublicRateLimitRegistry,
} from './rate-limit';
export { runPublicRead } from './read-policy';
export type { PublicReadOutcome } from './read-policy';
export {
  sanitizeUnavailableReason,
  toGenericUnavailable,
  isGenericUnavailableStatus,
} from './unavailable';
export type { GenericUnavailablePresentation } from './unavailable';
export {
  allowsAutomaticWriteRetry,
  classifyWriteFailureKind,
  planWriteFailureRecovery,
  resetPublicWriteCoalescing,
  runPublicWrite,
} from './write-policy';
export {
  cacheDomainForOperation,
  cachePolicyFromResponse,
  isCacheablePublishedDomain,
  isNeverCacheDomain,
  neverCachePolicy,
  publishedReadCachePolicy,
  NEVER_CACHE_DOMAINS,
  PUBLISHED_READ_DEFAULT_MAX_AGE_SECONDS,
  LEGAL_READ_DEFAULT_MAX_AGE_SECONDS,
} from './cache-policy';
export type { PublicCacheDomain, PublicQueryCachePolicy } from './cache-policy';
export {
  cacheTimingsFromHeaders,
  parseCacheControlHeader,
  readCacheControlFromResponse,
} from './cache-headers';
export {
  isQueryForDomain,
  isQueryForLocale,
  isQueryForRoute,
  isPublicQueryKey,
  localizedQueryKey,
  publicKeys,
  publicQueryKey,
} from './query-keys';
export type { PublicQueryKey, PublicQueryParams, PublicQueryRoute } from './query-keys';
export {
  cancelAllPublicQueries,
  cancelLocalePartition,
  cancelObsoletePublicQueries,
  routesForPathname,
} from './query-lifecycle';
export {
  buildPublicQueryOptions,
  createPublicQueryClientDefaults,
  queryOptionsForDomain,
} from './public-query';
export {
  clearApiDiagnostics,
  getApiDiagnosticsSnapshot,
  recordApiDiagnostic,
  subscribeToApiDiagnostics,
} from './diagnostics';
export type { SafeApiDiagnostic, SafeApiDiagnosticInput } from './diagnostics';
