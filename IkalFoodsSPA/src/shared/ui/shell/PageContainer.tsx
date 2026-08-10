import { classNames } from '@shared/ui/class-names';

import type { ElementType, HTMLAttributes, ReactNode } from 'react';

export type PageContainerProps = HTMLAttributes<HTMLElement> & {
  as?: ElementType;
  children: ReactNode;
  /** When true, uses main landmark with id for skip-link targets. */
  main?: boolean;
};

/**
 * Mobile-first page width, gutters, and fixed-nav clearance (M-010).
 */
export function PageContainer({
  as,
  children,
  className,
  main = true,
  ...rest
}: PageContainerProps) {
  const Component: ElementType = as ?? (main ? 'main' : 'div');
  return (
    <Component
      {...rest}
      className={classNames('page-container', className)}
      id={main ? (rest.id ?? 'main-content') : rest.id}
    >
      {children}
    </Component>
  );
}
