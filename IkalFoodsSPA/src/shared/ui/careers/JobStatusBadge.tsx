import { Badge } from '@shared/ui/Badge/Badge';
import { classNames } from '@shared/ui/class-names';

import type { BadgeTone } from '@shared/ui/Badge/Badge';

export type JobPublicStatus = string;

export type JobStatusBadgeProps = {
  className?: string;
  /** Localized display label — never color alone. */
  label: string;
  status?: JobPublicStatus | null;
};

function toneForStatus(status: JobPublicStatus | null | undefined): BadgeTone {
  switch (status) {
    case 'OPEN':
    case 'PUBLISHED':
      return 'success';
    case 'CLOSED':
    case 'UNAVAILABLE':
      return 'neutral';
    default:
      return 'information';
  }
}

/**
 * Server job status with text + icon + semantic color (M-016).
 * Missing/closed/unpublished routes still use generic unavailable at the page level.
 */
export function JobStatusBadge({ className, label, status }: JobStatusBadgeProps) {
  return (
    <Badge
      className={classNames('job-status-badge', className)}
      data-status={status ?? undefined}
      tone={toneForStatus(status)}
    >
      {label}
    </Badge>
  );
}
