import { classNames } from '@shared/ui/class-names';

import type { ElementType, HTMLAttributes, ReactNode } from 'react';

export type CardVariant = 'elevated' | 'tonal';

export type CardProps = HTMLAttributes<HTMLElement> & {
  as?: ElementType;
  children: ReactNode;
  /** Optional interactive state-layer treatment when the card is a control host. */
  interactive?: boolean;
  variant?: CardVariant;
};

/**
 * Elevated and tonal cards without persistent borders (M-003).
 * Separation uses tonal fill and/or soft elevation only.
 */
export function Card({
  as: Component = 'article',
  children,
  className,
  interactive = false,
  variant = 'elevated',
  ...rest
}: CardProps) {
  return (
    <Component
      {...rest}
      className={classNames(
        'm3-card',
        `m3-card--${variant}`,
        interactive && 'm3-card--interactive m3-state-layer',
        className,
      )}
      data-variant={variant}
    >
      {children}
    </Component>
  );
}
