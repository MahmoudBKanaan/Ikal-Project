import { rateLimitFixture, notFoundFixture, validationFixture } from './fixtures/response-fixtures';
import {
  allowsAutomaticWriteRetry,
  bindValidationFromFailure,
  handleConflictWithRefetch,
  interpretPublicClientResult,
  isGenericUnavailableFailure,
  parseRetryAfterSeconds,
  planWriteFailureRecovery,
  preserveSafeDraftInput,
  PublicRateLimitRegistry,
  resetPublicWriteCoalescing,
  resolveOfflineOperation,
  runPublicRead,
  runPublicWrite,
  sanitizeUnavailableReason,
  toGenericUnavailable,
  toReactHookFormErrors,
} from './public-client';

const meta = {
  requestId: '10000000-0000-4000-8000-000000000001',
  timestamp: '2026-08-02T12:00:00Z',
  locale: 'en',
  direction: 'LTR',
};

describe('L-007 generic unavailable', () => {
  it('maps 404 to a cause-safe unavailable presentation', () => {
    const failure = interpretPublicClientResult(
      {
        error: notFoundFixture.body,
        response: new Response(JSON.stringify(notFoundFixture.body), {
          status: 404,
          headers: notFoundFixture.headers,
        }),
      },
      () => null,
      { requestedLocale: 'en' },
    );

    expect(failure.ok).toBe(false);
    if (failure.ok) throw new Error('expected failure');
    expect(isGenericUnavailableFailure(failure.failureKind)).toBe(true);
    expect(toGenericUnavailable(failure)).toEqual({
      kind: 'generic-unavailable',
      titleKey: 'routes.unavailable.title',
      descriptionKey: 'routes.unavailable.description',
      actionKey: 'routes.unavailable.action',
      actionHref: '/',
      revealCause: false,
      supportRequestId: meta.requestId,
    });
    expect(sanitizeUnavailableReason('unpublished draft')).toBeNull();
  });
});

describe('L-008 conflict recovery', () => {
  it('refetches current data and preserves only safe draft fields', async () => {
    const draft = {
      senderName: 'Amina',
      subject: 'Hello',
      captchaToken: 'tok',
      cvFile: new File(['x'], 'cv.pdf', { type: 'application/pdf' }),
      internalNote: 'drop me',
    };

    const plan = preserveSafeDraftInput(draft, ['senderName', 'subject', 'captchaToken']);
    expect(plan.preservedDraft).toEqual({ senderName: 'Amina', subject: 'Hello' });
    expect(plan.discardedFields).toEqual(expect.arrayContaining(['captchaToken', 'cvFile', 'internalNote']));
    expect(plan.requireExplicitResubmit).toBe(true);

    const result = await handleConflictWithRefetch({
      draft,
      safeFieldNames: ['senderName', 'subject'],
      refetch: () => Promise.resolve({ version: 2 }),
    });
    expect(result.refetched).toEqual({ version: 2 });
    expect(result.plan.preservedDraft).toEqual({ senderName: 'Amina', subject: 'Hello' });
  });
});

describe('L-009 form validation binding', () => {
  it('binds 422/400 field and business errors for forms', () => {
    const failure = interpretPublicClientResult(
      {
        error: validationFixture.body,
        response: new Response(JSON.stringify(validationFixture.body), {
          status: 422,
          headers: validationFixture.headers,
        }),
      },
      () => null,
      { requestedLocale: 'en' },
    );
    expect(failure.ok).toBe(false);
    if (failure.ok) throw new Error('expected failure');

    const binding = bindValidationFromFailure(failure);
    expect(binding).not.toBeNull();
    expect(binding?.fieldErrorMap.senderName).toMatchObject({
      field: 'senderName',
      code: 'NotBlank',
      messageKey: 'validation.required',
    });
    expect(binding?.preserveSafeDraft).toBe(true);
    if (!binding) throw new Error('expected validation binding');
    expect(toReactHookFormErrors(binding)).toEqual({
      senderName: { type: 'NotBlank', message: 'validation.required' },
    });
  });
});

describe('L-010 Retry-After rate limits', () => {
  it('honors Retry-After windows in the public registry', () => {
    const registry = new PublicRateLimitRegistry();
    const now = 1_700_000_000_000;
    expect(parseRetryAfterSeconds(rateLimitFixture.headers['Retry-After'], now)).toBe(30);

    registry.block('contact.submit', 30, now);
    expect(registry.isBlocked('contact.submit', now)).toBe(true);
    expect(registry.remainingSeconds('contact.submit', now)).toBe(30);
    expect(registry.isBlocked('contact.submit', now + 30_000)).toBe(false);
  });

  it('blocks runPublicWrite while the Retry-After window is active', async () => {
    resetPublicWriteCoalescing();
    const registry = new PublicRateLimitRegistry();
    const now = 1_700_000_000_000;
    registry.block('contact.submit', 15, now);

    const invoke = vi.fn(() =>
      Promise.resolve({
        ok: true as const,
        data: { id: '1' },
        meta: {
          requestId: meta.requestId,
          timestamp: meta.timestamp,
          locale: 'en' as const,
          direction: 'ltr' as const,
        },
        status: 200,
        supportIds: {},
      }),
    );

    const blocked = await runPublicWrite({
      operationKey: 'contact.submit',
      invoke,
      rateLimitRegistry: registry,
      now: () => now,
      onlineProbe: () => true,
    });
    expect(blocked.ok).toBe(false);
    if (blocked.ok) throw new Error('expected block');
    expect(blocked.failureKind).toBe('rate-limited');
    expect(blocked.retryAfterSeconds).toBe(15);
    expect(invoke).not.toHaveBeenCalled();
  });
});

describe('L-011 5xx and adapter failures without duplicate writes', () => {
  it('never allows automatic write retry and coalesces in-flight writes', async () => {
    resetPublicWriteCoalescing();
    expect(allowsAutomaticWriteRetry('server-error')).toBe(false);
    expect(allowsAutomaticWriteRetry('network-error')).toBe(false);

    let resolveInvoke: ((value: unknown) => void) | undefined;
    const invoke = vi.fn(
      () =>
        new Promise((resolve) => {
          resolveInvoke = resolve;
        }),
    );

    const first = runPublicWrite({
      operationKey: 'job-application.submit',
      invoke: invoke as never,
      onlineProbe: () => true,
    });
    const second = runPublicWrite({
      operationKey: 'job-application.submit',
      invoke: invoke as never,
      onlineProbe: () => true,
    });

    expect(invoke).toHaveBeenCalledTimes(1);
    resolveInvoke?.({
      ok: false,
      failureKind: 'server-error',
      status: 500,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    });
    const [a, b] = await Promise.all([first, second]);
    expect(a).toBe(b);
    expect(a.ok).toBe(false);
    if (a.ok) throw new Error('expected failure');
    expect(planWriteFailureRecovery(a)).toEqual({
      automaticRetry: false,
      preserveSafeDraft: true,
      disableSubmit: false,
      waitSeconds: null,
      showRetryAction: true,
    });
    resetPublicWriteCoalescing();
  });
});

describe('L-012 offline read/write behavior', () => {
  it('allows cached reads and blocks writes while offline', async () => {
    expect(resolveOfflineOperation('read', () => false)).toMatchObject({
      allowCachedRead: true,
      allowWrite: false,
      allowNetwork: false,
      reason: 'offline-read-cache-only',
    });
    expect(resolveOfflineOperation('write', () => false)).toMatchObject({
      allowWrite: false,
      reason: 'offline-write-blocked',
    });

    const cachedRead = await runPublicRead({
      operationKey: 'pages.home',
      onlineProbe: () => false,
      readCache: () => ({ slug: 'home' }),
      invoke: () => Promise.reject(new Error('network must not be called offline')),
    });
    expect(cachedRead).toMatchObject({ ok: true, fromCache: true, data: { slug: 'home' } });

    const write = await runPublicWrite({
      operationKey: 'contact.submit',
      onlineProbe: () => false,
      invoke: () => Promise.reject(new Error('write must not run offline')),
    });
    expect(write.ok).toBe(false);
    if (write.ok) throw new Error('expected offline failure');
    expect(write.failureKind).toBe('network-offline');
  });
});
