import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';

import type { IconName } from '@shared/ui/Icon/icon-registry';
import type { ButtonHTMLAttributes, ReactNode } from 'react';

export type ChipVariant = 'filter' | 'category' | 'status' | 'qualifier';

type SharedChipProps = {
  children: ReactNode;
  className?: string;
  icon?: IconName;
  selected?: boolean;
  variant?: ChipVariant;
};

export type ChipProps = SharedChipProps &
  Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children' | 'className'>;

/**
 * M3 chips for filters, categories, status cues, and compact qualifiers (M-005).
 * Filter/category are controls; status/qualifier are non-interactive labels.
 */
export function Chip({
  children,
  className,
  disabled = false,
  icon,
  selected = false,
  type = 'button',
  variant = 'filter',
  ...rest
}: ChipProps) {
  const classes = classNames(
    'm3-chip',
    `m3-chip--${variant}`,
    (variant === 'filter' || variant === 'category') && 'm3-state-layer',
    selected && 'm3-chip--selected',
    className,
  );

  const content = (
    <>
      {icon ? <Icon className="m3-chip__icon" decorative name={icon} /> : null}
      <span className="m3-chip__label">{children}</span>
      {selected && variant === 'filter' ? (
        <Icon className="m3-chip__check" decorative name="success" />
      ) : null}
    </>
  );

  if (variant === 'status' || variant === 'qualifier') {
    return (
      <span className={classes} data-selected={selected || undefined} data-variant={variant}>
        {content}
      </span>
    );
  }

  return (
    <button
      {...rest}
      aria-pressed={variant === 'filter' ? selected : undefined}
      className={classes}
      data-selected={selected || undefined}
      data-variant={variant}
      disabled={disabled}
      type={type}
    >
      {content}
    </button>
  );
}
