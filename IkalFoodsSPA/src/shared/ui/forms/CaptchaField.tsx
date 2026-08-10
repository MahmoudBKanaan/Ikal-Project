import { classNames } from '@shared/ui/class-names';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { useEffect, useId, useRef } from 'react';

import type { CaptchaSessionMode } from '@shared/security/captcha-mode';

export type CaptchaFieldProps = {
  className?: string;
  /** Public site key only — never a secret verification key. */
  siteKey?: string;
  label: string;
  purposeText: string;
  unavailableTitle: string;
  unavailableDescription: string;
  onTokenChange?: (token: string | null) => void;
  /**
   * Optional host renderer for Turnstile/reCAPTCHA/etc.
   * When omitted and siteKey is missing, shows safe unavailable state.
   */
  renderWidget?: (host: HTMLElement, siteKey: string) => () => void;
  disabled?: boolean;
  /**
   * R-007/R-008: when `dev-not-required`, show a visible local-only banner.
   * Never use this mode in staging/production session resolution.
   */
  sessionMode?: CaptchaSessionMode;
  devModeLabel?: string | null;
};

/**
 * Provider-neutral CAPTCHA host with accessible purpose text (M-018).
 * The backend remains the verification boundary.
 */
export function CaptchaField({
  className,
  devModeLabel,
  disabled = false,
  label,
  onTokenChange,
  purposeText,
  renderWidget,
  sessionMode = 'unavailable',
  siteKey,
  unavailableDescription,
  unavailableTitle,
}: CaptchaFieldProps) {
  const labelId = useId();
  const hostRef = useRef<HTMLDivElement>(null);
  const providerAvailable = Boolean(siteKey && renderWidget && !disabled);
  const devMode = sessionMode === 'dev-not-required';

  useEffect(() => {
    if (devMode) {
      // Backend local profile does not require a token when captcha is disabled.
      onTokenChange?.('');
      return undefined;
    }
    if (!providerAvailable || !hostRef.current || !siteKey || !renderWidget) {
      onTokenChange?.(null);
      return undefined;
    }
    const host = hostRef.current;
    host.replaceChildren();
    const dispose = renderWidget(host, siteKey);
    return () => {
      dispose();
      host.replaceChildren();
      onTokenChange?.(null);
    };
  }, [devMode, onTokenChange, providerAvailable, renderWidget, siteKey]);

  return (
    <div
      className={classNames('captcha-field', className)}
      data-available={providerAvailable || devMode ? true : undefined}
      data-captcha-mode={sessionMode}
      data-dev-captcha={devMode ? 'true' : 'false'}
    >
      <p className="m3-field__label" id={labelId}>
        {label}
      </p>
      <p className="captcha-field__purpose type-body-small">{purposeText}</p>
      {devMode ? (
        <div
          className="captcha-field__dev-banner"
          data-testid="captcha-dev-mode"
          role="status"
        >
          <p className="type-label-large">{devModeLabel ?? 'DEV CAPTCHA mode'}</p>
          <p className="type-body-small">
            Local backend profile does not require a provider challenge. This path is disabled
            outside development environments.
          </p>
        </div>
      ) : null}
      {providerAvailable ? (
        <div
          aria-labelledby={labelId}
          className="captcha-field__host"
          ref={hostRef}
          role="group"
        />
      ) : null}
      {!providerAvailable && !devMode ? (
        <StatePanel
          description={unavailableDescription}
          title={unavailableTitle}
          variant="unavailable"
        />
      ) : null}
    </div>
  );
}
