import { describe, expect, it } from 'vitest';

import { DEFAULT_API_URL, normalizeApiUrl } from './api-url';

describe('normalizeApiUrl', () => {
  it('preserves USB reverse loopback for a physical Android device', () => {
    expect(normalizeApiUrl('http://127.0.0.1:8080')).toBe('http://127.0.0.1:8080');
  });

  it('preserves the Android emulator host alias when explicitly configured', () => {
    expect(normalizeApiUrl('http://10.0.2.2:8080')).toBe('http://10.0.2.2:8080');
  });

  it('removes a trailing slash', () => {
    expect(normalizeApiUrl('http://127.0.0.1:8080/')).toBe('http://127.0.0.1:8080');
  });

  it('uses USB loopback when no endpoint is configured', () => {
    expect(normalizeApiUrl(undefined)).toBe(DEFAULT_API_URL);
  });
});
