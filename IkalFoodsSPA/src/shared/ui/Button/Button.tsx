import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';

import type { ButtonHTMLAttributes, ReactNode } from 'react';

export type ButtonVariant = 'filled' | 'elevated' | 'tonal' | 'text';

export type ButtonProps = Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children'> & {
  children: ReactNode;
  /** Full-width primary actions on mobile forms. */
  fullWidth?: boolean;
  /** Shows a non-color-only busy state and disables the control. */
  loading?: boolean;
  variant?: ButtonVariant;
};

/**
 * M3-themed button with state layers, elevation, loading, disabled, and focus (M-001).
 */
export function Button({
  children,
  className,
  disabled = false,
  fullWidth = false,
  loading = false,
  type = 'button',
  variant = 'filled',
  ...rest
}: ButtonProps) {
  const isDisabled = disabled || loading;

  return (
    <button
      {...rest}
      aria-busy={loading || undefined}
      className={classNames(
        'm3-button',
        `m3-button--${variant}`,
        'm3-state-layer',
        fullWidth && 'm3-button--full-width',
        loading && 'm3-button--loading',
        className,
      )}
      data-variant={variant}
      disabled={isDisabled}
      type={type}
    >
      <span className="m3-button__content">
        {loading ? (
          <Icon className="m3-button__spinner" decorative name="progressActivity" />
        ) : null}
        <span className="m3-button__label">{children}</span>
      </span>
    </button>
  );
}
