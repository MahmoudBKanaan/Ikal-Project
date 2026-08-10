import {
  attachPublicRequestHeaders,
  clearAccidentalPrivateClientState,
  getResponseLocaleMetadata,
  interpretPublicClientResult,
  publicApiClient,
  resolvePublicApiBaseUrl,
  runPublicOperation,
} from '@shared/api/public-client';
import { runtimeConfig } from '@shared/config/runtime-config';
import { i18n } from '@shared/i18n/i18n';

const meta = {
  requestId: '10000000-0000-4000-8000-000000000001',
  timestamp: '2026-08-02T12:00:00Z',
  locale: 'en',
  direction: 'LTR',
};

describe('public API transport adapter', () => {
  it('resolves the configured local API origin for same-origin proxy mode', () => {
    expect(resolvePublicApiBaseUrl(runtimeConfig.apiBaseUrl)).toBe('');
    expect(publicApiClient.getConfig().baseUrl).toBe('');
  });

  it('attaches Accept-Language and UUID request/correlation IDs', async () => {
    await i18n.changeLanguage('en');
    let capturedRequest: Request | undefined;
    const result = await publicApiClient.get({
      baseUrl: 'https://example.test',
      fetch: (request) => {
        capturedRequest = request instanceof Request ? request : new Request(request);
        return Promise.resolve(
          new Response(
            JSON.stringify({
              success: true,
              data: {},
              error: null,
              meta: { ...meta, locale: 'en-US', direction: 'sideways' },
            }),
            { headers: { 'Content-Type': 'application/json' }, status: 200 },
          ),
        );
      },
      url: '/api/v1/public/pages/home',
    });

    expect(capturedRequest?.headers.get('Accept-Language')).toBe('en');
    expect(capturedRequest?.headers.get('X-Request-Id')).toMatch(
      /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu,
    );
    expect(capturedRequest?.headers.get('X-Correlation-Id')).toMatch(
      /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu,
    );
    expect(capturedRequest?.headers.get('Accept')).toBe('application/json');
    expect(result.response).toBeInstanceOf(Response);
    if (!result.response) throw new Error('Expected a response from the public client.');
    expect(getResponseLocaleMetadata(result.response)).toEqual({ direction: 'ltr', locale: 'en' });
    await i18n.changeLanguage('ar');
  });

  it('allows explicit header injection without inventing applicant auth headers', () => {
    const request = attachPublicRequestHeaders(new Request('https://example.test/api'), {
      locale: 'ar',
      requestId: '30000000-0000-4000-8000-000000000003',
      correlationId: '40000000-0000-4000-8000-000000000004',
    });
    expect(request.headers.get('Accept-Language')).toBe('ar');
    expect(request.headers.get('X-Request-Id')).toBe('30000000-0000-4000-8000-000000000003');
    expect(request.headers.get('X-Correlation-Id')).toBe('40000000-0000-4000-8000-000000000004');
    expect(request.headers.get('Authorization')).toBeNull();
  });

  it('normalizes successful SDK fields into PublicApiResult', async () => {
    const outcome = await runPublicOperation(
      () =>
        Promise.resolve({
          data: {
            success: true,
            data: { slug: 'home' },
            error: null,
            meta,
          },
          response: new Response(null, {
            status: 200,
            headers: {
              'X-Request-Id': meta.requestId,
              'X-Correlation-Id': '20000000-0000-4000-8000-000000000002',
            },
          }),
        }),
      (data) => data as { slug: string },
      { requestedLocale: 'en' },
    );

    expect(outcome.ok).toBe(true);
    if (!outcome.ok) throw new Error('expected success');
    expect(outcome.data).toEqual({ slug: 'home' });
    expect(outcome.supportIds).toEqual({
      requestId: meta.requestId,
      correlationId: '20000000-0000-4000-8000-000000000002',
    });
  });

  it('maps envelope failures and Retry-After without exposing internal detail', async () => {
    const outcome = await runPublicOperation(
      () =>
        Promise.resolve({
          error: {
            success: false,
            data: null,
            error: {
              code: 'rate_limit.exceeded',
              message: 'Too many requests.',
              messageAr: 'طلبات كثيرة.',
              details: [],
              fieldErrors: [],
            },
            meta,
          },
          response: new Response(null, {
            status: 429,
            headers: { 'Retry-After': '30', 'X-Request-Id': meta.requestId },
          }),
        }),
      () => null,
      { requestedLocale: 'en' },
    );

    expect(outcome.ok).toBe(false);
    if (outcome.ok) throw new Error('expected failure');
    expect(outcome.failureKind).toBe('rate-limited');
    expect(outcome.retryAfterSeconds).toBe(30);
    expect(outcome.error?.code).toBe('rate_limit.exceeded');
  });

  it('handles unexpected 401 without introducing applicant login and clears private flow state', () => {
    sessionStorage.setItem('ikal.public.flow.cv-token', 'secret');
    sessionStorage.setItem('unrelated', 'keep');

    const outcome = interpretPublicClientResult(
      {
        error: {
          success: false,
          data: null,
          error: {
            code: 'security.authentication_failed',
            message: 'Authentication failed.',
            messageAr: null,
            details: [],
            fieldErrors: [],
          },
          meta,
        },
        response: new Response(null, { status: 401 }),
      },
      () => null,
      { requestedLocale: 'en' },
    );

    expect(outcome.ok).toBe(false);
    if (outcome.ok) throw new Error('expected failure');
    expect(outcome.failureKind).toBe('unexpected-auth');
    expect(outcome.privateStateCleared).toBe(true);
    expect(sessionStorage.getItem('ikal.public.flow.cv-token')).toBeNull();
    expect(sessionStorage.getItem('unrelated')).toBe('keep');
    // Explicit: no redirect or login route is produced by the transport layer.
    expect('loginPath' in outcome).toBe(false);
  });

  it('handles 403 as permission-denied unavailable without retry guidance for auth probing', () => {
    const outcome = interpretPublicClientResult(
      {
        error: {
          success: false,
          data: null,
          error: {
            code: 'security.access_denied',
            message: 'Access denied.',
            messageAr: null,
            details: [],
            fieldErrors: [],
          },
          meta,
        },
        response: new Response(null, { status: 403 }),
      },
      () => null,
      { requestedLocale: 'ar' },
    );

    expect(outcome.ok).toBe(false);
    if (outcome.ok) throw new Error('expected failure');
    expect(outcome.failureKind).toBe('permission-denied');
    expect(outcome.privateStateCleared).toBe(true);
  });

  it('clears only known private key prefixes', () => {
    sessionStorage.setItem('ikal.public.private.note', 'x');
    sessionStorage.setItem('other', 'y');
    clearAccidentalPrivateClientState();
    expect(sessionStorage.getItem('ikal.public.private.note')).toBeNull();
    expect(sessionStorage.getItem('other')).toBe('y');
  });
});
