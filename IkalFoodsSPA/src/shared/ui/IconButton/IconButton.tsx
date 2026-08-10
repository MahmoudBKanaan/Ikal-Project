import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';

import type { IconName } from '@shared/ui/Icon/icon-registry';
import type { ButtonHTMLAttributes } from 'react';

export type IconButtonPurpose =
  | 'language'
  | 'menu'
  | 'back'
  | 'share'
  | 'clear'
  | 'text-size';

export type IconButtonVariant = 'tonal' | 'standard' | 'filled';

const purposeIcon: Readonly<Record<IconButtonPurpose, IconName>> = {
  back: 'back',
  clear: 'clear',
  language: 'language',
  menu: 'menu',
  share: 'share',
  'text-size': 'textSize',
};

export type IconButtonProps = Omit<
  ButtonHTMLAttributes<HTMLButtonElement>,
  'children' | 'aria-label'
> & {
  /** Accessible name is required; icons alone are never sufficient. */
  label: string;
  purpose: IconButtonPurpose;
  variant?: IconButtonVariant;
};

/**
 * Tonal/standard/filled icon-only actions for chrome utilities (M-002).
 */
export function IconButton({
  className,
  disabled = false,
  label,
  purpose,
  type = 'button',
  variant = 'tonal',
  ...rest
}: IconButtonProps) {
  return (
    <button
      {...rest}
      aria-label={label}
      className={classNames(
        'm3-icon-button',
        `m3-icon-button--${variant}`,
        'm3-state-layer',
        className,
      )}
      data-purpose={purpose}
      data-variant={variant}
      disabled={disabled}
      type={type}
    >
      <Icon decorative name={purposeIcon[purpose]} />
    </button>
  );
}
