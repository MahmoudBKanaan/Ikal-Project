import type { ApiError, ApiMeta } from '../generated/types.gen';

export type ContractMeta = Required<
  Pick<ApiMeta, 'requestId' | 'timestamp' | 'locale' | 'direction'>
>;

export type ErrorEnvelope = {
  success: false;
  error: Required<Pick<ApiError, 'code' | 'message' | 'messageAr'>> &
    Pick<ApiError, 'details' | 'fieldErrors'>;
  meta: ContractMeta;
};

export type HttpFixture<TBody> = {
  scenario: string;
  status: number;
  headers: Record<string, string>;
  body: TBody;
};

export type UploadTransportFixture = {
  scenario: 'interrupted-upload';
  phase: 'direct-object-upload';
  transportError: {
    name: 'TypeError';
    message: string;
  };
  expected: {
    retryable: true;
    reuseCompletionToken: false;
    submitApplication: false;
  };
};

export const fixtureMeta: ContractMeta = {
  requestId: '10000000-0000-4000-8000-000000000001',
  timestamp: '2026-08-02T12:00:00Z',
  locale: 'ar',
  direction: 'rtl',
};

export const responseHeaders = {
  'Content-Type': 'application/json',
  'X-Request-Id': fixtureMeta.requestId,
} as const;
