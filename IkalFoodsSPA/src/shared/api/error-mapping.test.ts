import {
  isGenericUnavailableFailure,
  isUnexpectedAuthFailure,
  mapHttpStatusToFailureKind,
  mapPublicFailureKind,
  mapStableErrorCodeToFailureKind,
  shouldSuppressRetry,
  STABLE_PUBLIC_ERROR_CODES,
} from './error-mapping';

describe('public error mapping', () => {
  it('maps stable backend codes to public failure kinds', () => {
    expect(mapStableErrorCodeToFailureKind(STABLE_PUBLIC_ERROR_CODES.notFound)).toBe('not-found');
    expect(mapStableErrorCodeToFailureKind(STABLE_PUBLIC_ERROR_CODES.authenticationFailed)).toBe(
      'unexpected-auth',
    );
    expect(mapStableErrorCodeToFailureKind(STABLE_PUBLIC_ERROR_CODES.accessDenied)).toBe(
      'permission-denied',
    );
    expect(mapStableErrorCodeToFailureKind(STABLE_PUBLIC_ERROR_CODES.rateLimitExceeded)).toBe(
      'rate-limited',
    );
  });

  it('maps HTTP status when codes are absent', () => {
    expect(mapHttpStatusToFailureKind(401)).toBe('unexpected-auth');
    expect(mapHttpStatusToFailureKind(403)).toBe('permission-denied');
    expect(mapHttpStatusToFailureKind(404)).toBe('not-found');
    expect(mapHttpStatusToFailureKind(500)).toBe('server-error');
  });

  it('prefers stable codes over status and never invents login flows', () => {
    expect(
      mapPublicFailureKind({
        status: 500,
        error: { code: STABLE_PUBLIC_ERROR_CODES.notFound },
      }),
    ).toBe('not-found');
    expect(isUnexpectedAuthFailure('unexpected-auth')).toBe(true);
    expect(isGenericUnavailableFailure('permission-denied')).toBe(true);
    expect(shouldSuppressRetry('unexpected-auth')).toBe(true);
    expect(shouldSuppressRetry('permission-denied')).toBe(true);
  });
});

describe('X-001 error normalization matrix', () => {
  it.each([
    [400, 'validation'],
    [422, 'validation'],
    [401, 'unexpected-auth'],
    [403, 'permission-denied'],
    [404, 'not-found'],
    [409, 'conflict'],
    [413, 'payload-too-large'],
    [429, 'rate-limited'],
    [500, 'server-error'],
    [502, 'server-error'],
    [503, 'server-error'],
  ] as const)('maps HTTP %s → %s', (status, kind) => {
    expect(mapHttpStatusToFailureKind(status)).toBe(kind);
  });

  it.each([
    [STABLE_PUBLIC_ERROR_CODES.validationFailed, 'validation'],
    [STABLE_PUBLIC_ERROR_CODES.requestInvalid, 'validation'],
    [STABLE_PUBLIC_ERROR_CODES.businessRule, 'business-rule'],
    [STABLE_PUBLIC_ERROR_CODES.integrationError, 'server-error'],
    [STABLE_PUBLIC_ERROR_CODES.uploadFailed, 'validation'],
    [STABLE_PUBLIC_ERROR_CODES.conflict, 'conflict'],
    [STABLE_PUBLIC_ERROR_CODES.internalError, 'server-error'],
  ] as const)('maps stable code %s → %s', (code, kind) => {
    expect(mapStableErrorCodeToFailureKind(code)).toBe(kind);
  });

  it('normalizes null status to network-error and suppresses retry for auth/unavailable', () => {
    expect(mapPublicFailureKind({ status: null })).toBe('network-error');
    expect(shouldSuppressRetry('unexpected-auth')).toBe(true);
    expect(shouldSuppressRetry('not-found')).toBe(true);
    expect(isGenericUnavailableFailure('not-found')).toBe(true);
  });
});
