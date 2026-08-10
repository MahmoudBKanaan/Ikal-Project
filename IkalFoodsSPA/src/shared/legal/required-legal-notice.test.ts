import {
  allowsConsentDependentSubmit,
  resolveLegalNoticeAvailability,
} from './required-legal-notice';

import type { PublicLegalDocumentResponse } from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';

function ok(
  data: PublicLegalDocumentResponse,
): PublicApiResult<PublicLegalDocumentResponse> {
  return {
    ok: true,
    data,
    meta: {
      requestId: undefined,
      timestamp: undefined,
      locale: 'en',
      direction: 'ltr',
    },
    status: 200,
    supportIds: {},
  };
}

describe('required-legal-notice (T-006)', () => {
  it('blocks consent while loading or when unavailable', () => {
    expect(
      allowsConsentDependentSubmit(
        resolveLegalNoticeAvailability(undefined, { isLoading: true, isPending: false }),
      ),
    ).toBe(false);

    expect(
      allowsConsentDependentSubmit(
        resolveLegalNoticeAvailability(
          {
            ok: false,
            failureKind: 'not-found',
            status: 404,
            error: null,
            meta: null,
            retryAfterSeconds: null,
            supportIds: {},
            privateStateCleared: false,
          },
          { isLoading: false, isPending: false },
        ),
      ),
    ).toBe(false);
  });

  it('allows consent only for published title+body notice', () => {
    const available = resolveLegalNoticeAvailability(
      ok({
        type: 'PRIVACY_POLICY',
        title: 'Privacy',
        body: 'Body text',
        version: '1.0',
      }),
      { isLoading: false, isPending: false },
    );
    expect(available.status).toBe('published');
    expect(allowsConsentDependentSubmit(available)).toBe(true);

    const emptyBody = resolveLegalNoticeAvailability(
      ok({ type: 'PRIVACY_POLICY', title: 'Privacy', body: '  ' }),
      { isLoading: false, isPending: false },
    );
    expect(allowsConsentDependentSubmit(emptyBody)).toBe(false);
  });
});
