import { buildJobDetailProjection } from '@entities/job/job-detail-model';
import {
  isGuessedOrEmptyJobId,
  isJobGenericUnavailableResult,
} from '@entities/job/job-unavailable';
import { usePublicJob } from '@entities/job/use-public-job';
import { JobGenericUnavailable } from '@features/careers/JobGenericUnavailable';
import { isServedFromCache, type CachedAwarePublicResult } from '@shared/api/cached-query-result';
import { LocalizedInstant } from '@shared/i18n/LocalizedInstant';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { Badge } from '@shared/ui/Badge/Badge';
import { JobStatusBadge } from '@shared/ui/careers/JobStatusBadge';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { Icon } from '@shared/ui/Icon/Icon';
import { SafeBackLink } from '@shared/ui/links/SafeBackLink';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { getRouteApi, Link } from '@tanstack/react-router';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';

import type { PublicJobResponse } from '@shared/api/generated/types.gen';
import type { PublicApiFailure } from '@shared/api/public-result';

const jobDetailRouteApi = getRouteApi('/careers/$jobId');

function asJobFailure(
  result: CachedAwarePublicResult<PublicJobResponse> | undefined,
): PublicApiFailure | null {
  if (!result) return null;
  if (result.ok) return null;
  return result;
}

function asJobSuccessData(
  result: CachedAwarePublicResult<PublicJobResponse> | undefined,
): PublicJobResponse | null {
  if (!result?.ok) return null;
  return result.data;
}

/**
 * Job Detail: GET /api/v1/public/jobs/{id} (Q-009–Q-015).
 * Q-013: one generic unavailable for every non-applicable job identity.
 * Q-014: applicant privacy from published APPLICANT_PRIVACY_NOTICE.
 */
export function JobDetailRoute() {
  const { t, i18n } = useTranslation();
  const { jobId: rawId } = jobDetailRouteApi.useParams();
  const jobId = rawId.trim();
  const guessedId = isGuessedOrEmptyJobId(jobId);

  const jobQuery = usePublicJob(guessedId ? '' : jobId);
  const jobResult = jobQuery.data;
  const loading = !guessedId && (jobQuery.isLoading || jobQuery.isPending);
  const fromCache = isServedFromCache(jobResult);

  const successData = guessedId ? null : asJobSuccessData(jobResult);
  const failureData = guessedId ? null : asJobFailure(jobResult);

  const projection = useMemo(() => {
    if (!successData) return null;
    return buildJobDetailProjection(successData, i18n.language);
  }, [i18n.language, successData]);

  const unavailable =
    guessedId ||
    (!loading && failureData !== null && isJobGenericUnavailableResult(failureData)) ||
    (!loading && successData !== null && projection === null);

  const transportFailure =
    !loading && failureData !== null && !isJobGenericUnavailableResult(failureData)
      ? failureData
      : null;

  const canApply = Boolean(projection?.isApplicable);

  const documentTitle = useMemo(() => {
    if (unavailable || !projection) {
      return `${t('routes.unavailable.title')} · ${t('foundation.title')}`;
    }
    return `${projection.title} · ${t('foundation.title')}`;
  }, [unavailable, projection, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: projection?.sections[0]?.paragraphs[0] ?? t('routes.jobDetail.title'),
    noIndex: unavailable || !projection,
  });

  return (
    <PageContainer
      className="job-detail-route"
      data-locale={i18n.language}
      data-route="job-detail"
      lang={i18n.language}
    >
      <div className="job-detail-route__back">
        <SafeBackLink fallback="/careers" label={t('shell.backToCareers')} />
      </div>

      {loading ? (
        <section
          aria-busy="true"
          aria-label={t('network.loading')}
          className="job-detail-route__section"
          data-testid="job-detail-loading"
        >
          <Skeleton height="6rem" variant="rectangular" />
          <Skeleton height="10rem" variant="rectangular" />
        </section>
      ) : null}

      {fromCache && !unavailable ? (
        <p className="job-detail-route__stale type-label-large" data-state="stale" role="status">
          {t('network.stale')}
        </p>
      ) : null}

      {/* Q-013: one surface — never reveal closed vs expired vs missing vs guessed */}
      {unavailable ? (
        <JobGenericUnavailable
          failure={
            failureData
              ? {
                  failureKind: failureData.failureKind,
                  status: failureData.status,
                  supportIds: failureData.supportIds,
                  error: failureData.error,
                }
              : null
          }
        />
      ) : null}

      {transportFailure ? (
        <StatePanel
          description={t('network.error')}
          onRetry={() => {
            void jobQuery.refetch();
          }}
          title={t('network.unavailable')}
          variant={transportFailure.failureKind === 'network-offline' ? 'offline' : 'error'}
        />
      ) : null}

      {projection && !unavailable ? (
        <>
          <header className="job-detail-route__summary" data-testid="job-detail-summary">
            <div className="job-detail-route__summary-top">
              <h1 className="type-headline-large" id="job-detail-title">
                {projection.title}
              </h1>
              <JobStatusBadge label={t('routes.careers.statusOpen')} status="OPEN" />
            </div>
            <div className="job-detail-route__meta type-label-medium">
              {projection.jobTypeLabel ? (
                <span className="job-detail-route__meta-item">
                  <Icon decorative name="work" />
                  {projection.jobTypeLabel}
                </span>
              ) : null}
              {projection.locationLabel ? (
                <span className="job-detail-route__meta-item">
                  <Icon decorative name="location" />
                  {projection.locationLabel}
                </span>
              ) : null}
              {projection.contextLabel ? (
                <span className="job-detail-route__meta-item">
                  <Icon decorative name="business" />
                  {projection.contextLabel}
                </span>
              ) : null}
              {projection.publishedAt ? (
                <span className="job-detail-route__meta-item">
                  <Icon decorative name="article" />
                  <LocalizedInstant value={projection.publishedAt} />
                </span>
              ) : null}
              {projection.jobType ? (
                <Badge tone="information">{projection.jobTypeLabel}</Badge>
              ) : null}
            </div>
          </header>

          {projection.sections.map((section) => (
            <section
              aria-labelledby={`job-detail-${section.id}-heading`}
              className="job-detail-route__section"
              data-section={section.kind}
              data-testid={`job-detail-section-${section.kind}`}
              key={section.id}
            >
              <h2 className="type-headline-small" id={`job-detail-${section.id}-heading`}>
                {t(`routes.jobDetail.${section.titleKey}`)}
              </h2>
              {section.kind === 'requirements' ? (
                <ol className="job-detail-route__requirements type-body-large">
                  {section.paragraphs.map((requirement) => (
                    <li key={requirement.slice(0, 48)}>{requirement}</li>
                  ))}
                </ol>
              ) : (
                <div className="job-detail-route__prose">
                  {section.paragraphs.map((paragraph) => (
                    <p className="type-body-large" key={paragraph.slice(0, 48)}>
                      {paragraph}
                    </p>
                  ))}
                </div>
              )}
            </section>
          ))}

          <div
            aria-hidden="true"
            data-invents-benefits="false"
            data-invents-closing-date="false"
            data-invents-response-promise="false"
            data-invents-salary="false"
            data-invents-sponsorship="false"
            hidden
          />

          <div className="job-detail-route__apply" data-testid="job-detail-apply">
            {canApply ? (
              <Link
                className="m3-button m3-button--filled m3-state-layer job-detail-route__apply-button"
                data-apply-enabled="true"
                params={{ jobId: projection.id }}
                to="/careers/$jobId/apply"
              >
                {t('routes.careers.apply')}
              </Link>
            ) : (
              <p className="type-body-medium" data-apply-enabled="false" role="status">
                {t('routes.jobDetail.applyUnavailable')}
              </p>
            )}
          </div>

          <footer className="job-detail-route__footer">
            <Link className="m3-button m3-button--text m3-state-layer" to="/careers">
              {t('routes.jobDetail.viewAllRoles')}
            </Link>
            <Link className="m3-button m3-button--text m3-state-layer" to="/about">
              {t('chrome.about')}
            </Link>
          </footer>
        </>
      ) : null}
    </PageContainer>
  );
}
