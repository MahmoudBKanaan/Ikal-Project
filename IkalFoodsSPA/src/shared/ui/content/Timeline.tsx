import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';

import type { IconName } from '@shared/ui/Icon/icon-registry';
import type { ReactNode } from 'react';

export type TimelineItem = Readonly<{
  id: string;
  title: string;
  description?: string;
  period?: string;
  icon?: IconName;
}>;

export type TimelineProps = {
  className?: string;
  items: readonly TimelineItem[];
  /** Accessible name for the list. */
  label: string;
};

/**
 * Accessible vertical timeline with business icons (M-014).
 * Only backend-supplied milestones should be passed in.
 */
export function Timeline({ className, items, label }: TimelineProps) {
  if (items.length === 0) return null;

  return (
    <ol aria-label={label} className={classNames('m3-timeline', 'content-timeline', className)}>
      {items.map((item) => (
        <li className="m3-timeline__item content-timeline__item" key={item.id}>
          <div className="content-timeline__marker" aria-hidden="true">
            <Icon decorative name={item.icon ?? 'business'} />
          </div>
          <div className="content-timeline__body">
            {item.period ? (
              <p className="content-timeline__period type-label-medium">{item.period}</p>
            ) : null}
            <h3 className="content-timeline__title type-title-small">{item.title}</h3>
            {item.description ? (
              <p className="content-timeline__description type-body-medium">{item.description}</p>
            ) : null}
          </div>
        </li>
      ))}
    </ol>
  );
}

export type TimelineExpandableProps = TimelineProps & {
  expanded?: boolean;
  onToggle?: () => void;
  toggleLabel: ReactNode;
};

/** Optional expand/collapse wrapper for long timelines. */
export function TimelineExpandable({
  expanded = true,
  onToggle,
  toggleLabel,
  ...timelineProps
}: TimelineExpandableProps) {
  return (
    <div className="content-timeline-expandable">
      {onToggle ? (
        <button
          aria-expanded={expanded}
          className="m3-button m3-button--text m3-state-layer"
          onClick={onToggle}
          type="button"
        >
          {toggleLabel}
        </button>
      ) : null}
      {expanded ? <Timeline {...timelineProps} /> : null}
    </div>
  );
}
