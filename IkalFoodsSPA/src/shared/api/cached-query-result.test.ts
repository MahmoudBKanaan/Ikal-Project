import { preferCachedSuccessOnTransportFailure, isServedFromCache } from './cached-query-result';

import type { PublicApiResult } from './public-result';

const success: PublicApiResult<{ slug: string }> = {
  ok: true,
  data: { slug: 'home' },
  meta: {
    requestId: '10000000-0000-4000-8000-000000000001',
    timestamp: '2026-08-02T12:00:00Z',
    locale: 'en',
    direction: 'ltr',
  },
  status: 200,
  supportIds: {},
};

const offline: PublicApiResult<{ slug: string }> = {
  ok: false,
  failureKind: 'network-offline',
  status: null,
  error: null,
  meta: null,
  retryAfterSeconds: null,
  supportIds: {},
  privateStateCleared: false,
};

describe('cached public results (N-010)', () => {
  it('returns live success unchanged', () => {
    expect(preferCachedSuccessOnTransportFailure(success, undefined)).toEqual(success);
  });

  it('serves previous success when offline', () => {
    const result = preferCachedSuccessOnTransportFailure(offline, success);
    expect(result.ok).toBe(true);
    if (!result.ok) throw new Error('expected cache');
    expect(result.data).toEqual({ slug: 'home' });
    expect(isServedFromCache(result)).toBe(true);
  });

  it('does not mask not-found with cache', () => {
    const missing: PublicApiResult<{ slug: string }> = {
      ...offline,
      failureKind: 'not-found',
      status: 404,
    };
    expect(preferCachedSuccessOnTransportFailure(missing, success)).toEqual(missing);
  });
});
