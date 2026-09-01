import { resolveCaptchaSession, resolveCaptchaTokenForSubmit } from './captcha-mode';

import type { RuntimeConfig } from '@shared/config/runtime-config';

function config(partial: Partial<RuntimeConfig>): RuntimeConfig {
  return Object.freeze({
    apiBaseUrl: '',
    apiDiagnosticsEnabled: true,
    appEnvironment: 'local',
    captchaSiteKey: undefined,
    cookieConsentEnabled: false,
    dataSource: 'backend',
    isDevelopment: true,
    publicAssetOrigin: undefined,
    ...partial,
  });
}

describe('captcha mode (R-007–R-008)', () => {
  it('uses dev-not-required only in local/dev/test without a site key', () => {
    const session = resolveCaptchaSession(config({ appEnvironment: 'local' }));
    expect(session.mode).toBe('dev-not-required');
    expect(session.isDevMode).toBe(true);
    expect(session.diagnosticLabel).toMatch(/DEV CAPTCHA/i);
  });

  it('never enables SPA CAPTCHA bypass in production or staging', () => {
    expect(
      resolveCaptchaSession(
        config({ appEnvironment: 'production', isDevelopment: false, captchaSiteKey: undefined }),
      ).isDevMode,
    ).toBe(false);
    expect(
      resolveCaptchaSession(
        config({ appEnvironment: 'staging', isDevelopment: false, captchaSiteKey: undefined }),
      ).mode,
    ).toBe('unavailable');
  });

  it('uses provider mode when a site key is configured', () => {
    const session = resolveCaptchaSession(
      config({ captchaSiteKey: 'pk_test', appEnvironment: 'local' }),
    );
    expect(session.mode).toBe('provider');
    expect(session.isDevMode).toBe(false);
  });

  it('resolves submit tokens without inventing provider tokens in dev mode', () => {
    const dev = resolveCaptchaSession(config({ appEnvironment: 'local' }));
    expect(resolveCaptchaTokenForSubmit(dev, undefined)).toEqual({
      ok: true,
      captchaToken: undefined,
    });

    const provider = resolveCaptchaSession(
      config({ captchaSiteKey: 'pk', appEnvironment: 'production', isDevelopment: false }),
    );
    expect(resolveCaptchaTokenForSubmit(provider, undefined).ok).toBe(false);
    expect(resolveCaptchaTokenForSubmit(provider, 'widget-token')).toEqual({
      ok: true,
      captchaToken: 'widget-token',
    });
  });
});
