import { networkStateKey } from '@shared/i18n/localized-fallbacks';
import { Button } from '@shared/ui/Button/Button';
import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';
import { useTranslation } from 'react-i18next';

import type { IconName } from '@shared/ui/Icon/icon-registry';
import type { ReactNode } from 'react';

export type StatePanelVariant =
  | 'loading'
  | 'empty'
  | 'unavailable'
  | 'error'
  | 'offline'
  | 'rate-limited'
  | 'success'
  | 'information';

export type StatePanelProps = {
  variant: StatePanelVariant;
  title?: string;
  description?: string;
  className?: string;
  /** Optional retry for recoverable error/offline/rate-limit states. */
  onRetry?: () => void;
  retryLabel?: string;
  children?: ReactNode;
  icon?: IconName;
};

const variantIcon: Readonly<Record<StatePanelVariant, IconName>> = {
  empty: 'search',
  error: 'error',
  information: 'information',
  loading: 'progressActivity',
  offline: 'warning',
  'rate-limited': 'warning',
  success: 'success',
  unavailable: 'information',
};

const variantTone: Readonly<Record<StatePanelVariant, string>> = {
  empty: 'information',
  error: 'error',
  information: 'information',
  loading: 'information',
  offline: 'warning',
  'rate-limited': 'warning',
  success: 'success',
  unavailable: 'information',
};

/**
 * Shared empty / error / offline / rate-limit / success panel (M-015).
 * Status always pairs icon + text, never color alone.
 */
export function StatePanel({
  children,
  className,
  description,
  icon,
  onRetry,
  retryLabel,
  title,
  variant,
}: StatePanelProps) {
  const { t } = useTranslation();
  const resolvedIcon = icon ?? variantIcon[variant];
  const tone = variantTone[variant];

  const defaultTitle =
    title ??
    (variant === 'loading'
      ? t(networkStateKey('loading'))
      : variant === 'offline'
        ? t(networkStateKey('offline'))
        : variant === 'unavailable' || variant === 'empty'
          ? t(networkStateKey('unavailable'))
          : variant === 'error'
            ? t(networkStateKey('error'))
            : variant === 'rate-limited'
              ? t(networkStateKey('error'))
              : undefined);

  const defaultDescription =
    description ??
    (variant === 'offline'
      ? t(networkStateKey('offline'))
      : variant === 'error'
        ? t(networkStateKey('error'))
        : undefined);

  return (
    <div
      className={classNames(
        'state-panel',
        'state-message',
        className,
      )}
      data-state={tone}
      data-variant={variant}
      role={variant === 'error' || variant === 'offline' ? 'alert' : 'status'}
    >
      <div className="state-panel__header">
        <Icon
          className={classNames(
            'state-panel__icon',
            variant === 'loading' && 'm3-button__spinner',
          )}
          decorative
          name={resolvedIcon}
        />
        {defaultTitle ? <h2 className="state-panel__title type-title-large">{defaultTitle}</h2> : null}
      </div>
      {defaultDescription ? (
        <p className="state-panel__description type-body-large">{defaultDescription}</p>
      ) : null}
      {children}
      {onRetry ? (
        <Button className="state-panel__retry" onClick={onRetry} type="button" variant="tonal">
          {retryLabel ?? t(networkStateKey('retry'))}
        </Button>
      ) : null}
    </div>
  );
}
