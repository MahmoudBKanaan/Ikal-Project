import { recordApiDiagnostic } from '@shared/api/diagnostics';
import { runtimeConfig, type RuntimeConfig } from '@shared/config/runtime-config';

/**
 * CAPTCHA session policy for public writes (R-007, R-008).
 *
 * Backend default: `ikal.security.public-form-captcha.enabled=false` outside production
 * → verifier.required() is false and tokens are not enforced.
 * Production enables captcha and never uses the SPA dev path.
 */

export type CaptchaSessionMode = 'provider' | 'dev-not-required' | 'unavailable';

export type CaptchaSession = Readonly<{
  mode: CaptchaSessionMode;
  /**
   * True only for local/development/test when CAPTCHA is not provider-backed.
   * Always false in staging/production even if misconfigured.
   */
  isDevMode: boolean;
  /** Human-visible local marker for diagnostics and UI banners. */
  diagnosticLabel: string | null;
}>;

const DEV_ENVIRONMENTS = new Set(['local', 'development', 'test']);

export function resolveCaptchaSession(
  config: RuntimeConfig = runtimeConfig,
): CaptchaSession {
  const isProdLike =
    config.appEnvironment === 'production' || config.appEnvironment === 'staging';

  // R-008: staging/production never use a SPA-side CAPTCHA bypass.
  if (isProdLike) {
    if (config.captchaSiteKey) {
      return Object.freeze({
        mode: 'provider',
        isDevMode: false,
        diagnosticLabel: null,
      });
    }
    return Object.freeze({
      mode: 'unavailable',
      isDevMode: false,
      diagnosticLabel: null,
    });
  }

  // Dev profiles with a real site key still use the provider widget.
  if (config.captchaSiteKey) {
    return Object.freeze({
      mode: 'provider',
      isDevMode: false,
      diagnosticLabel: null,
    });
  }

  // Matches backend default (captcha not required in non-production profile).
  if (DEV_ENVIRONMENTS.has(config.appEnvironment)) {
    return Object.freeze({
      mode: 'dev-not-required',
      isDevMode: true,
      diagnosticLabel: 'DEV CAPTCHA: not required by local backend profile',
    });
  }

  return Object.freeze({
    mode: 'unavailable',
    isDevMode: false,
    diagnosticLabel: null,
  });
}

/** Records a safe, token-free diagnostic when the local CAPTCHA mode is active. */
export function recordCaptchaDevModeDiagnostic(session: CaptchaSession = resolveCaptchaSession()): void {
  if (!session.isDevMode) return;
  recordApiDiagnostic({
    operationName: 'captcha.dev-mode',
    phase: 'response',
  });
}

/**
 * Builds the captchaToken value for the write payload.
 * Dev-not-required → omit token (backend notRequired).
 * Provider → require a non-empty widget token.
 */
export function resolveCaptchaTokenForSubmit(
  session: CaptchaSession,
  widgetToken: string | undefined,
): Readonly<{ ok: true; captchaToken?: string } | { ok: false; reason: 'missing-token' | 'unavailable' }> {
  if (session.mode === 'dev-not-required' && session.isDevMode) {
    return { ok: true, captchaToken: undefined };
  }
  if (session.mode === 'provider') {
    const token = widgetToken?.trim();
    if (!token) return { ok: false, reason: 'missing-token' };
    return { ok: true, captchaToken: token };
  }
  return { ok: false, reason: 'unavailable' };
}
