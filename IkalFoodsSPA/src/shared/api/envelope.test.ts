import { ApiEnvelopeError, normalizeApiEnvelope } from './envelope';

const meta = {
  requestId: '10000000-0000-4000-8000-000000000001',
  timestamp: '2026-08-02T12:00:00Z',
  locale: 'ar-SA',
  direction: 'RTL',
};

describe('normalizeApiEnvelope', () => {
  it('normalizes a success envelope and locale metadata', () => {
    const result = normalizeApiEnvelope(
      {
        success: true,
        data: { slug: 'home' },
        error: null,
        meta,
      },
      (data) => data as { slug: string },
      { requestedLocale: 'ar' },
    );

    expect(result).toEqual({
      success: true,
      data: { slug: 'home' },
      error: null,
      meta: {
        requestId: meta.requestId,
        timestamp: meta.timestamp,
        locale: 'ar',
        direction: 'rtl',
      },
    });
  });

  it('normalizes failure envelopes including field errors and string details', () => {
    const result = normalizeApiEnvelope(
      {
        success: false,
        data: null,
        error: {
          code: 'validation.failed',
          message: 'Validation failed.',
          messageAr: 'تعذر التحقق من المدخلات.',
          details: ['one'],
          fieldErrors: [
            {
              field: 'senderName',
              code: 'NotBlank',
              message: 'Required',
              rejectedValue: null,
            },
          ],
        },
        meta,
      },
      () => {
        throw new Error('parseData must not run for failures');
      },
    );

    expect(result.success).toBe(false);
    if (result.success) throw new Error('expected failure');
    expect(result.error.code).toBe('validation.failed');
    expect(result.error.fieldErrors).toEqual([
      {
        field: 'senderName',
        code: 'NotBlank',
        message: 'Required',
        rejectedValue: null,
      },
    ]);
    expect(result.error.details).toEqual(['one']);
  });

  it('prefers a safe header request id when meta omits a valid one', () => {
    const result = normalizeApiEnvelope(
      {
        success: true,
        data: true,
        error: null,
        meta: { ...meta, requestId: 'not-a-uuid', locale: 'en-US', direction: 'LTR' },
      },
      (data) => data,
      { headerRequestId: '20000000-0000-4000-8000-000000000002', requestedLocale: 'en' },
    );

    expect(result.meta.requestId).toBe('20000000-0000-4000-8000-000000000002');
    expect(result.meta.locale).toBe('en');
  });

  it('rejects non-envelope bodies', () => {
    expect(() => normalizeApiEnvelope({ ok: true }, (data) => data)).toThrow(ApiEnvelopeError);
  });
});
