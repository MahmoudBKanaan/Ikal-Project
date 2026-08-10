import type { NormalizedApiError } from './envelope';

/**
 * Public-safe failure kinds for route/feature UX.
 * Never map a kind to applicant login, profile, or application-status navigation.
 */
export type PublicFailureKind =
  | 'validation'
  | 'not-found'
  | 'conflict'
  | 'rate-limited'
  | 'server-error'
  | 'network-offline'
  | 'network-error'
  | 'contract-error'
  | 'unexpected-auth'
  | 'permission-denied'
  | 'payload-too-large'
  | 'business-rule';

/** Stable machine codes documented for the public/backend envelope. */
export const STABLE_PUBLIC_ERROR_CODES = {
  validationFailed: 'validation.failed',
  requestInvalid: 'request.invalid',
  requestBodyTooLarge: 'request.body_too_large',
  authenticationFailed: 'security.authentication_failed',
  accessDenied: 'security.access_denied',
  notFound: 'resource.not_found',
  notFoundOrAccessDenied: 'resource.not_found_or_access_denied',
  conflict: 'resource.conflict',
  businessRule: 'business.rule_violation',
  integrationError: 'integration.error',
  uploadFailed: 'upload.failed',
  rateLimitExceeded: 'rate_limit.exceeded',
  internalError: 'internal.error',
} as const;

export type StablePublicErrorCode =
  (typeof STABLE_PUBLIC_ERROR_CODES)[keyof typeof STABLE_PUBLIC_ERROR_CODES];

const codeToKind: Readonly<Record<string, PublicFailureKind>> = {
  [STABLE_PUBLIC_ERROR_CODES.validationFailed]: 'validation',
  [STABLE_PUBLIC_ERROR_CODES.requestInvalid]: 'validation',
  [STABLE_PUBLIC_ERROR_CODES.requestBodyTooLarge]: 'payload-too-large',
  [STABLE_PUBLIC_ERROR_CODES.authenticationFailed]: 'unexpected-auth',
  [STABLE_PUBLIC_ERROR_CODES.accessDenied]: 'permission-denied',
  [STABLE_PUBLIC_ERROR_CODES.notFound]: 'not-found',
  [STABLE_PUBLIC_ERROR_CODES.notFoundOrAccessDenied]: 'not-found',
  [STABLE_PUBLIC_ERROR_CODES.conflict]: 'conflict',
  [STABLE_PUBLIC_ERROR_CODES.businessRule]: 'business-rule',
  [STABLE_PUBLIC_ERROR_CODES.integrationError]: 'server-error',
  [STABLE_PUBLIC_ERROR_CODES.uploadFailed]: 'validation',
  [STABLE_PUBLIC_ERROR_CODES.rateLimitExceeded]: 'rate-limited',
  [STABLE_PUBLIC_ERROR_CODES.internalError]: 'server-error',
};

/**
 * Maps HTTP status to a public failure kind when envelope code is absent or unknown.
 * 401/403 never imply applicant authentication flows.
 */
export function mapHttpStatusToFailureKind(status: number): PublicFailureKind {
  switch (status) {
    case 400:
    case 422:
      return 'validation';
    case 401:
      return 'unexpected-auth';
    case 403:
      return 'permission-denied';
    case 404:
      return 'not-found';
    case 409:
      return 'conflict';
    case 413:
      return 'payload-too-large';
    case 429:
      return 'rate-limited';
    default:
      if (status >= 500) return 'server-error';
      return 'contract-error';
  }
}

export function mapStableErrorCodeToFailureKind(
  code: string | undefined,
): PublicFailureKind | null {
  if (!code) return null;
  return codeToKind[code] ?? null;
}

/**
 * Prefer stable machine codes; fall back to status; never invent login redirects.
 */
export function mapPublicFailureKind(input: {
  status: number | null;
  error?: Pick<NormalizedApiError, 'code'> | null;
}): PublicFailureKind {
  const fromCode = mapStableErrorCodeToFailureKind(input.error?.code);
  if (fromCode) return fromCode;
  if (input.status === null) return 'network-error';
  return mapHttpStatusToFailureKind(input.status);
}

/**
 * Whether the failure should use the generic public unavailable surface
 * (missing, inactive, unpublished, unauthorized, or concealed).
 */
export function isGenericUnavailableFailure(kind: PublicFailureKind): boolean {
  return kind === 'not-found' || kind === 'permission-denied' || kind === 'unexpected-auth';
}

/**
 * 401 on anonymous public routes is unexpected. Routes must clear accidental private
 * client state and show a safe unavailable/session message without applicant login.
 */
export function isUnexpectedAuthFailure(kind: PublicFailureKind): boolean {
  return kind === 'unexpected-auth';
}

export function isConflictFailure(kind: PublicFailureKind): boolean {
  return kind === 'conflict';
}

export function isValidationFailure(kind: PublicFailureKind): boolean {
  return kind === 'validation' || kind === 'business-rule' || kind === 'payload-too-large';
}

export function isRateLimitedFailure(kind: PublicFailureKind): boolean {
  return kind === 'rate-limited';
}

export function isServerOrAdapterFailure(kind: PublicFailureKind): boolean {
  return kind === 'server-error' || kind === 'network-error' || kind === 'contract-error';
}

export function isOfflineFailure(kind: PublicFailureKind): boolean {
  return kind === 'network-offline';
}

/**
 * 403 must not be retried as an authorization probe and must not disclose protected content.
 * Public writes also never auto-retry 5xx (see write-policy); this helper is for read UX.
 */
export function shouldSuppressRetry(kind: PublicFailureKind): boolean {
  return (
    kind === 'permission-denied' ||
    kind === 'unexpected-auth' ||
    kind === 'not-found' ||
    kind === 'validation' ||
    kind === 'rate-limited' ||
    kind === 'payload-too-large' ||
    kind === 'business-rule'
  );
}
