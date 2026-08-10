import { describe, expect, it } from 'vitest';

import { parseRuntimeConfig } from './runtime-config';

describe('parseRuntimeConfig', () => {
  it('provides safe local defaults', () => {
    expect(parseRuntimeConfig({})).toMatchObject({
      apiBaseUrl: '',
      apiDiagnosticsEnabled: false,
      appEnvironment: 'local',
      cookieConsentEnabled: false,
      isDevelopment: true,
    });
  });

  it('rejects URLs containing credentials without exposing their values', () => {
    expect(() =>
      parseRuntimeConfig({ VITE_API_BASE_URL: 'https://user:secret@example.test' }),
    ).toThrow('VITE_API_BASE_URL');
  });

  it('parses public feature configuration', () => {
    expect(
      parseRuntimeConfig({
        VITE_API_BASE_URL: '/api',
        VITE_API_DIAGNOSTICS_ENABLED: 'true',
        VITE_APP_ENV: 'production',
        VITE_COOKIE_CONSENT_ENABLED: 'true',
        VITE_PUBLIC_ASSET_ORIGIN: 'https://assets.example.test/',
      }),
    ).toEqual({
      apiBaseUrl: '/api',
      apiDiagnosticsEnabled: false,
      appEnvironment: 'production',
      captchaSiteKey: undefined,
      cookieConsentEnabled: true,
      isDevelopment: false,
      publicAssetOrigin: 'https://assets.example.test',
    });
  });
});
