import { fixtureMeta, responseHeaders } from './fixture-support';

import type { ErrorEnvelope, HttpFixture, UploadTransportFixture } from './fixture-support';
import type { ApiResponseApplicantCvFileReceipt } from '../generated/types.gen';

const cleanFileId = '20000000-0000-4000-8000-000000000001';

export const cleanUploadFixture = {
  scenario: 'upload-clean',
  status: 200,
  headers: responseHeaders,
  body: {
    success: true,
    data: { fileId: cleanFileId, scanStatus: 'CLEAN', status: 'ACTIVE' },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ApiResponseApplicantCvFileReceipt>;

export const pendingUploadFixture = {
  scenario: 'upload-pending',
  status: 200,
  headers: responseHeaders,
  body: {
    success: true,
    data: {
      fileId: '20000000-0000-4000-8000-000000000002',
      scanStatus: 'PENDING',
      status: 'PENDING',
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ApiResponseApplicantCvFileReceipt>;

export const rejectedUploadFixture = {
  scenario: 'upload-rejected',
  status: 200,
  headers: responseHeaders,
  body: {
    success: true,
    data: {
      fileId: '20000000-0000-4000-8000-000000000003',
      scanStatus: 'INFECTED',
      status: 'REJECTED',
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ApiResponseApplicantCvFileReceipt>;

export const expiredGrantFixture = {
  scenario: 'expired-grant',
  status: 400,
  headers: responseHeaders,
  body: {
    success: false,
    error: {
      code: 'request.invalid',
      message: 'The upload grant is no longer valid.',
      messageAr: 'لم يعد تصريح الرفع صالحاً.',
      details: [],
      fieldErrors: [],
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ErrorEnvelope>;

export const interruptedUploadFixture = {
  scenario: 'interrupted-upload',
  phase: 'direct-object-upload',
  transportError: {
    name: 'TypeError',
    message: 'Simulated local object-storage connection interruption.',
  },
  expected: {
    retryable: true,
    reuseCompletionToken: false,
    submitApplication: false,
  },
} satisfies UploadTransportFixture;

export const scannerFailureFixture = {
  scenario: 'scanner-failure',
  status: 200,
  headers: responseHeaders,
  body: {
    success: true,
    data: {
      fileId: '20000000-0000-4000-8000-000000000004',
      scanStatus: 'FAILED',
      status: 'QUARANTINED',
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ApiResponseApplicantCvFileReceipt>;
