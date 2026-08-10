import {
  isGuessedOrEmptyJobId,
  isJobGenericUnavailableKind,
  isJobGenericUnavailableResult,
  toJobGenericUnavailable,
} from './job-unavailable';

import type { PublicApiResult } from '@shared/api/public-result';

describe('job unavailable (Q-013)', () => {
  it('treats not-found, permission, auth, business-rule, and 410 as one kind class', () => {
    expect(isJobGenericUnavailableKind('not-found')).toBe(true);
    expect(isJobGenericUnavailableKind('permission-denied')).toBe(true);
    expect(isJobGenericUnavailableKind('unexpected-auth')).toBe(true);
    expect(isJobGenericUnavailableKind('business-rule')).toBe(true);
    expect(isJobGenericUnavailableKind('network-offline')).toBe(false);
  });

  it('maps distinct failures to an identical cause-safe surface', () => {
    const closed = toJobGenericUnavailable({
      failureKind: 'not-found',
      status: 404,
      supportIds: {},
      error: null,
    });
    const guessed = toJobGenericUnavailable(null);
    expect(closed.surface).toBe('job-generic-unavailable');
    expect(guessed.surface).toBe(closed.surface);
    expect(closed.revealCause).toBe(false);
    expect(guessed.revealCause).toBe(false);
    expect(closed.titleKey).toBe(guessed.titleKey);
    expect(closed.descriptionKey).toBe(guessed.descriptionKey);
    expect(JSON.stringify(closed)).not.toMatch(/CLOSED|unpublished|expired/i);
  });

  it('flags non-uuid and empty ids as guessed', () => {
    expect(isGuessedOrEmptyJobId('')).toBe(true);
    expect(isGuessedOrEmptyJobId('not-a-job')).toBe(true);
    expect(isGuessedOrEmptyJobId('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1')).toBe(false);
  });

  it('classifies API results without revealing disposition', () => {
    const missing: PublicApiResult<{ id: string }> = {
      ok: false,
      failureKind: 'not-found',
      status: 404,
      error: null,
      meta: null,
      retryAfterSeconds: null,
      supportIds: {},
      privateStateCleared: false,
    };
    expect(isJobGenericUnavailableResult(missing)).toBe(true);
  });
});
