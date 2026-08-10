import { LocalizedInstant } from '@shared/i18n/LocalizedInstant';
import { Card } from '@shared/ui/Card/Card';
import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';
import { Link } from '@tanstack/react-router';

import { JobStatusBadge } from './JobStatusBadge';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';
import type { IconName } from '@shared/ui/Icon/icon-registry';

export type JobCardProps = {
  job: PublicJobResponse;
  className?: string;
  /** Localized job-type label when the enum is mapped by the route. */
  jobTypeLabel?: string;
  locationLabel?: string;
  /** Brand/company context when supplied by the projection. */
  contextLabel?: string;
  statusLabel?: string;
  status?: string | null;
  viewLabel: string;
  /** When false, omit apply affordance (e.g. unavailable role). */
  showApply?: boolean;
  applyLabel?: string;
};

function jobTypeFallback(jobType: PublicJobResponse['jobType']): string | undefined {
  return jobType?.replaceAll('_', ' ').toLowerCase();
}

function MetaRow({
  icon,
  label,
  testId,
}: {
  icon: IconName;
  label: string;
  testId?: string;
}) {
  return (
    <span className="job-card__meta-item" data-testid={testId}>
      <Icon className="job-card__meta-icon" decorative name={icon} />
      <span>{label}</span>
    </span>
  );
}

/**
 * Job summary card with business icons and a single primary navigation action (M-016 / Q-005–Q-006).
 */
export function JobCard({
  applyLabel,
  className,
  contextLabel,
  job,
  jobTypeLabel,
  locationLabel,
  showApply = false,
  status,
  statusLabel,
  viewLabel,
}: JobCardProps) {
  const id = job.id?.trim();
  const title = job.title?.trim() ?? '—';
  const summary = job.description?.trim();
  const typeLabel = jobTypeLabel ?? jobTypeFallback(job.jobType);
  return (
    <Card className={classNames('job-card', className)} variant="elevated">
      <div className="job-card__body">
        <div className="job-card__header">
          <h3 className="job-card__title type-title-medium">{title}</h3>
          {statusLabel ? <JobStatusBadge label={statusLabel} status={status} /> : null}
        </div>
        <div className="job-card__meta type-label-medium">
          {typeLabel ? <MetaRow icon="work" label={typeLabel} testId="job-card-type" /> : null}
          {locationLabel ? (
            <MetaRow icon="location" label={locationLabel} testId="job-card-location" />
          ) : null}
          {contextLabel ? (
            <MetaRow icon="business" label={contextLabel} testId="job-card-context" />
          ) : null}
          {job.publishedAt ? (
            <span className="job-card__meta-item" data-testid="job-card-date">
              <Icon className="job-card__meta-icon" decorative name="article" />
              <LocalizedInstant value={job.publishedAt} />
            </span>
          ) : null}
        </div>
        {summary ? <p className="job-card__summary type-body-medium">{summary}</p> : null}
        <div className="job-card__actions">
          {id ? (
            <Link
              className="m3-button m3-button--tonal m3-state-layer"
              params={{ jobId: id }}
              to="/careers/$jobId"
            >
              {viewLabel}
            </Link>
          ) : null}
          {showApply && id && applyLabel ? (
            <Link
              className="m3-button m3-button--filled m3-state-layer"
              params={{ jobId: id }}
              to="/careers/$jobId/apply"
            >
              {applyLabel}
            </Link>
          ) : null}
        </div>
      </div>
    </Card>
  );
}
