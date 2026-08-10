import { toJobGenericUnavailable } from '@entities/job/job-unavailable';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { Link } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

import type { PublicApiFailure } from '@shared/api/public-result';

type JobGenericUnavailableProps = {
  failure?: Pick<PublicApiFailure, 'failureKind' | 'status' | 'supportIds' | 'error'> | null;
};

/**
 * Q-013: single unavailable surface for closed / unpublished / expired / missing / guessed jobs.
 * Never prints backend cause strings.
 */
export function JobGenericUnavailable({ failure = null }: JobGenericUnavailableProps) {
  const { t } = useTranslation();
  const model = toJobGenericUnavailable(failure);

  return (
    <div
      data-reveal-cause="false"
      data-surface="job-generic-unavailable"
      data-testid="job-detail-unavailable"
    >
      <StatePanel
        description={t('routes.unavailable.description')}
        title={t('routes.unavailable.title')}
        variant="unavailable"
      >
        <Link className="m3-button m3-button--tonal m3-state-layer" to="/careers">
          {t('shell.backToCareers')}
        </Link>
      </StatePanel>
      {/* model retained for support id / future diagnostics without reveal */}
      <span aria-hidden="true" data-support-request-id={model.supportRequestId ?? ''} hidden />
    </div>
  );
}
