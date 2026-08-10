import { fixtureMeta, responseHeaders } from './fixture-support';

import type { ErrorEnvelope, HttpFixture } from './fixture-support';
import type {
  ApiResponseListPublicJobResponse,
  ApiResponsePublicPageResponse,
} from '../generated/types.gen';

export const successPageFixture = {
  scenario: 'success',
  status: 200,
  headers: responseHeaders,
  body: {
    success: true,
    data: {
      slug: 'home',
      title: 'إكال للأغذية',
      pageType: 'HOME',
      publishedAt: '2026-08-02T10:00:00Z',
      contentBlocks: [
        {
          blockKey: 'hero',
          type: 'HERO',
          sortOrder: 1,
          content: 'محتوى تطويري وهمي قابل لإعادة الضبط',
        },
      ],
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ApiResponsePublicPageResponse>;

export const emptyJobsFixture = {
  scenario: 'empty',
  status: 200,
  headers: responseHeaders,
  body: {
    success: true,
    data: [],
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ApiResponseListPublicJobResponse>;

export const validationFixture = {
  scenario: 'validation',
  status: 400,
  headers: responseHeaders,
  body: {
    success: false,
    error: {
      code: 'validation.failed',
      message: 'Validation failed.',
      messageAr: 'تعذر التحقق من المدخلات.',
      details: [],
      fieldErrors: [
        {
          field: 'senderName',
          code: 'NotBlank',
          message: 'Sender name is required.',
          rejectedValue: null,
        },
      ],
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ErrorEnvelope>;

export const notFoundFixture = {
  scenario: 'not-found',
  status: 404,
  headers: responseHeaders,
  body: {
    success: false,
    error: {
      code: 'resource.not_found',
      message: 'The requested resource is unavailable.',
      messageAr: 'المورد المطلوب غير متاح.',
      details: [],
      fieldErrors: [],
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ErrorEnvelope>;

export const conflictFixture = {
  scenario: 'conflict',
  status: 409,
  headers: responseHeaders,
  body: {
    success: false,
    error: {
      code: 'resource.conflict',
      message: 'The resource changed. Refresh and try again.',
      messageAr: 'تغير المورد. حدّث الصفحة وحاول مرة أخرى.',
      details: [],
      fieldErrors: [],
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ErrorEnvelope>;

export const rateLimitFixture = {
  scenario: 'rate-limit',
  status: 429,
  headers: {
    ...responseHeaders,
    'Retry-After': '30',
  },
  body: {
    success: false,
    error: {
      code: 'rate_limit.exceeded',
      message: 'Too many requests. Try again later.',
      messageAr: 'طلبات كثيرة. حاول لاحقاً.',
      details: [],
      fieldErrors: [],
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ErrorEnvelope>;

export const serverFailureFixture = {
  scenario: 'server-failure',
  status: 500,
  headers: responseHeaders,
  body: {
    success: false,
    error: {
      code: 'internal.error',
      message: 'The service is temporarily unavailable.',
      messageAr: 'الخدمة غير متاحة مؤقتاً.',
      details: [],
      fieldErrors: [],
    },
    meta: fixtureMeta,
  },
} satisfies HttpFixture<ErrorEnvelope>;
