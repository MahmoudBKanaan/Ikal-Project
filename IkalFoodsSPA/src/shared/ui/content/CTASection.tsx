import { classNames } from '@shared/ui/class-names';
import { Link } from '@tanstack/react-router';

import type { ReactNode } from 'react';

export type CTASectionProps = {
  title: string;
  description?: string;
  actionLabel: string;
  actionTo: string;
  className?: string;
  /** Olive full-width call-to-action surface. */
  variant?: 'primary' | 'tonal';
  children?: ReactNode;
};

/**
 * Full-width call-to-action panel with clear destination (M-015).
 */
export function CTASection({
  actionLabel,
  actionTo,
  children,
  className,
  description,
  title,
  variant = 'primary',
}: CTASectionProps) {
  return (
    <section
      className={classNames('cta-section', `cta-section--${variant}`, className)}
      data-variant={variant}
    >
      <div className="cta-section__copy">
        <h2 className="cta-section__title type-headline-small">{title}</h2>
        {description ? (
          <p className="cta-section__description type-body-large">{description}</p>
        ) : null}
        {children}
      </div>
      <Link
        className={classNames(
          'm3-button',
          'm3-state-layer',
          'cta-section__action',
          variant === 'primary' ? 'm3-button--elevated' : 'm3-button--filled',
        )}
        to={actionTo}
      >
        {actionLabel}
      </Link>
    </section>
  );
}
