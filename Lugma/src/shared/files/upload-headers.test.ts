import { describe, expect, it } from 'vitest';

import { headersForBinaryUpload } from './upload-headers';

describe('headersForBinaryUpload', () => {
  it('keeps Content-Type and drops Content-Length regardless of case', () => {
    expect(
      headersForBinaryUpload({
        'Content-Type': 'image/jpeg',
        'Content-Length': '2048',
        'content-length': '12',
        'x-amz-meta-purpose': 'profile',
      }),
    ).toEqual({
      'Content-Type': 'image/jpeg',
      'x-amz-meta-purpose': 'profile',
    });
  });
});
