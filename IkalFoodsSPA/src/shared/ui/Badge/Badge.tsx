import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';

import type { IconName } from '@shared/ui/Icon/icon-registry';
import type { HTMLAttributes, ReactNode } from 'react';

export type BadgeTone = 'success' | 'information' | 'warning' | 'error' | 'neutral';

const defaultToneIcon: Readonly<Record<BadgeTone, IconName | null>> = {
  error: 'error',
  information: 'information',
  neutral: null,
  success: 'success',
  warning: 'warning',
};

export type BadgeProps = HTMLAttributes<HTMLSpanElement> & {
  children: ReactNode;
  /** Optional override; defaults to a semantic icon for non-neutral tones. */
  icon?: IconName | null;
  /** When true, status is announced to assistive tech (use sparingly for live updates). */
  live?: boolean;
  tone?: BadgeTone;
};

/**
 * Accessible status badge combining text, icon, and semantic color (M-006).
 * Status never relies on color alone.
 */
export function Badge({
  children,
  className,
  icon,
  live = false,
  tone = 'neutral',
  ...rest
}: BadgeProps) {
  const resolvedIcon = icon === undefined ? defaultToneIcon[tone] : icon;

  return (
    <span
      {...rest}
      aria-live={live ? 'polite' : undefined}
      className={classNames('m3-badge', `m3-badge--${tone}`, className)}
      data-tone={tone}
      role={live ? 'status' : undefined}
    >
      {resolvedIcon ? (
        <Icon className="m3-badge__icon" decorative name={resolvedIcon} />
      ) : null}
      <span className="m3-badge__label">{children}</span>
    </span>
  );
}

/** Explicit status-label alias for job/public status chips that read as labels, not filters. */
export function StatusLabel({ className, ...props }: BadgeProps) {
  return <Badge {...props} className={classNames('m3-status-label', className)} />;
}
