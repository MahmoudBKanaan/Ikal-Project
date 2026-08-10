import { resolvePublicApiBaseUrl } from './base-url';

describe('resolvePublicApiBaseUrl', () => {
  it('uses an empty base for same-origin / Vite proxy mode', () => {
    expect(resolvePublicApiBaseUrl('')).toBe('');
    expect(resolvePublicApiBaseUrl('/')).toBe('');
  });

  it('preserves a root-relative API prefix without a trailing slash', () => {
    expect(resolvePublicApiBaseUrl('/gateway')).toBe('/gateway');
    expect(resolvePublicApiBaseUrl('/gateway/')).toBe('/gateway');
  });

  it('uses only the origin for absolute public API URLs', () => {
    expect(resolvePublicApiBaseUrl('https://api.example.test')).toBe('https://api.example.test');
    expect(resolvePublicApiBaseUrl('https://api.example.test/v1/')).toBe('https://api.example.test');
  });

  it('rejects credentials embedded in the origin', () => {
    expect(() => resolvePublicApiBaseUrl('https://user:pass@api.example.test')).toThrow(
      /Invalid public API/,
    );
  });
});
