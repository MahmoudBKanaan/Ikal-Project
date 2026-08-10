import { classNames } from '@shared/ui/class-names';

export type SkeletonProps = {
  className?: string;
  /** Decorative placeholder height; defaults to one text line. */
  height?: string | number;
  /** Number of stacked lines for text blocks. */
  lines?: number;
  variant?: 'text' | 'title' | 'circular' | 'rectangular' | 'card';
  width?: string | number;
};

/**
 * Loading skeletons that are not announced as meaningful content (M-009).
 */
export function Skeleton({
  className,
  height,
  lines = 1,
  variant = 'text',
  width,
}: SkeletonProps) {
  if (variant === 'card') {
    return (
      <div
        aria-hidden="true"
        className={classNames('m3-skeleton', 'm3-skeleton--card', className)}
      >
        <span className="m3-skeleton m3-skeleton--rectangular m3-skeleton--media" />
        <span className="m3-skeleton m3-skeleton--title" />
        <span className="m3-skeleton m3-skeleton--text" />
        <span className="m3-skeleton m3-skeleton--text" style={{ width: '70%' }} />
      </div>
    );
  }

  if (lines > 1 && (variant === 'text' || variant === 'title')) {
    return (
      <div aria-hidden="true" className={classNames('m3-skeleton-stack', className)}>
        {Array.from({ length: lines }, (_, index) => (
          <span
            className={classNames('m3-skeleton', `m3-skeleton--${variant}`)}
            key={index}
            style={{
              width: index === lines - 1 ? '70%' : width,
              height,
            }}
          />
        ))}
      </div>
    );
  }

  return (
    <span
      aria-hidden="true"
      className={classNames('m3-skeleton', `m3-skeleton--${variant}`, className)}
      style={{ width, height }}
    />
  );
}
