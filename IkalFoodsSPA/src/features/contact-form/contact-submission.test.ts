import {
  allowsAutomaticWriteRetry,
  planWriteFailureRecovery,
  resetPublicWriteCoalescing,
  runPublicWrite,
} from '@shared/api/write-policy';

import { parseContactSubmission } from './contact-submission';

describe('contact submission (R-009–R-010)', () => {
  it('parses submission receipt without inventing fields', () => {
    expect(
      parseContactSubmission({
        id: '10000000-0000-4000-8000-000000000070',
        status: 'NEW',
        submittedAt: '2026-08-02T12:00:00Z',
      }),
    ).toMatchObject({
      id: '10000000-0000-4000-8000-000000000070',
      status: 'NEW',
    });
  });

  it('never allows automatic write retries for contact failures', () => {
    expect(allowsAutomaticWriteRetry('server-error')).toBe(false);
    expect(allowsAutomaticWriteRetry('network-error')).toBe(false);
    expect(allowsAutomaticWriteRetry('rate-limited')).toBe(false);
  });
});

describe('X-006 Contact duplicate prevention and safe retry', () => {
  beforeEach(() => {
    resetPublicWriteCoalescing();
  });

  it('coalesces concurrent contact.submit writes into a single network invoke', async () => {
    let resolveInvoke: ((value: unknown) => void) | undefined;
    const invoke = vi.fn(
      () =>
        new Promise((resolve) => {
          resolveInvoke = resolve;
        }),
    );

    const first = runPublicWrite({
      operationKey: 'contact.submit',
      invoke: invoke as never,
      onlineProbe: () => true,
    });
    const second = runPublicWrite({
      operationKey: 'contact.submit',
      invoke: invoke as never,
      onlineProbe: () => true,
    });

    expect(invoke).toHaveBeenCalledTimes(1);
    resolveInvoke?.({
      ok: true,
      data: { id: '1', status: 'NEW' },
      meta: null,
      status: 201,
      supportIds: {},
    });
    const [a, b] = await Promise.all([first, second]);
    expect(a).toBe(b);
    resetPublicWriteCoalescing();
  });

  it('plans safe retry after 5xx without automatic replay', () => {
    const plan = planWriteFailureRecovery({
      failureKind: 'server-error',
      retryAfterSeconds: null,
    });
    expect(plan).toEqual({
      automaticRetry: false,
      preserveSafeDraft: true,
      disableSubmit: false,
      waitSeconds: null,
      showRetryAction: true,
    });
    expect(allowsAutomaticWriteRetry('server-error')).toBe(false);
  });

  it('blocks submit during rate-limit window but still never auto-retries', () => {
    const plan = planWriteFailureRecovery({
      failureKind: 'rate-limited',
      retryAfterSeconds: 45,
    });
    expect(plan.automaticRetry).toBe(false);
    expect(plan.disableSubmit).toBe(true);
    expect(plan.waitSeconds).toBe(45);
    expect(plan.preserveSafeDraft).toBe(true);
    expect(plan.showRetryAction).toBe(true);
  });

  it('preserves draft after network offline and surfaces explicit retry', () => {
    const plan = planWriteFailureRecovery({
      failureKind: 'network-offline',
      retryAfterSeconds: null,
    });
    expect(plan.automaticRetry).toBe(false);
    expect(plan.preserveSafeDraft).toBe(true);
    expect(plan.disableSubmit).toBe(true);
    expect(plan.showRetryAction).toBe(true);
  });
});
