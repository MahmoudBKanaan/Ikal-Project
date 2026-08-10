import { classNames } from '@shared/ui/class-names';

import type { ElementType, HTMLAttributes, ReactNode } from 'react';

/**
 * Ikal tonal surface roles mapped from Material 3 system colors (M-004).
 */
export type SurfaceTone =
  | 'surface'
  | 'surface-dim'
  | 'surface-bright'
  | 'container-lowest'
  | 'container-low'
  | 'container'
  | 'container-high'
  | 'container-highest';

export type SurfaceElevation = 'none' | 'resting' | 'sticky' | 'menu' | 'sheet' | 'dialog';

export type SurfaceProps = HTMLAttributes<HTMLElement> & {
  as?: ElementType;
  children?: ReactNode;
  elevation?: SurfaceElevation;
  tone?: SurfaceTone;
};

/**
 * Surface / SurfaceContainer primitive — no persistent borders; elevation is optional.
 */
export function Surface({
  as: Component = 'div',
  children,
  className,
  elevation = 'none',
  tone = 'surface',
  ...rest
}: SurfaceProps) {
  return (
    <Component
      {...rest}
      className={classNames(
        'm3-surface-tone',
        `m3-surface-tone--${tone}`,
        elevation !== 'none' && `m3-surface-tone--elev-${elevation}`,
        className,
      )}
      data-elevation={elevation}
      data-tone={tone}
    >
      {children}
    </Component>
  );
}

/** Explicit SurfaceContainer alias for container tonal steps. */
export function SurfaceContainer({
  tone = 'container',
  ...rest
}: Omit<SurfaceProps, 'tone'> & {
  tone?: Extract<
    SurfaceTone,
    | 'container-lowest'
    | 'container-low'
    | 'container'
    | 'container-high'
    | 'container-highest'
  >;
}) {
  return <Surface {...rest} tone={tone} />;
}
