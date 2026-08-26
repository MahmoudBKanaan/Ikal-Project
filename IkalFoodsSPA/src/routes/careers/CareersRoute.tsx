import {
  buildCareersJobList,
  filterJobsByQuery,
  filterJobsByType,
  jobTypeOptionsFromList,
  paginateJobs,
  sortJobsByNewest,
  CAREERS_CLIENT_PAGE_SIZE,
} from '@entities/job/careers-list-model';
import {
  restoreCareersScrollPosition,
  saveCareersScrollPosition,
} from '@entities/job/careers-list-state';
import { jobTypeLabel } from '@entities/job/job-type-label';
import {
  careersSearchToRouter,
  parseCareersSearch,
  type CareersListSearch,
} from '@entities/job/jobs-query';
import { usePublicJobs } from '@entities/job/use-public-jobs';
import { ApplicantPrivacyAccess } from '@features/careers/ApplicantPrivacyAccess';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { JobCard } from '@shared/ui/careers/JobCard';
import { JobFilterSheet } from '@shared/ui/careers/JobFilterSheet';
import { JobSearchField } from '@shared/ui/careers/JobSearchField';
import { Chip } from '@shared/ui/Chip/Chip';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { getRouteApi, Link } from '@tanstack/react-router';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';

const careersRouteApi = getRouteApi('/careers');
const LIVE_SEARCH_DELAY_MS = 200;

/**
 * Careers list: GET /api/v1/public/jobs (Q-001–Q-008).
 * Search, type filter, and load-more are client-side over the published list (M-010).
 * Query/page/filter live in URL; scroll restores on return from Job Detail (Q-008).
 */
export function CareersRoute() {
  const { t, i18n } = useTranslation();
  const rawSearch = careersRouteApi.useSearch();
  const navigate = careersRouteApi.useNavigate();
  const search = useMemo(
    () => parseCareersSearch(rawSearch as Record<string, unknown>),
    [rawSearch],
  );

  // Draft keeps typing responsive; a short debounce commits live search to the URL (Q-008).
  const [draftQuery, setDraftQuery] = useState(search.query ?? '');
  const [filterSheetOpen, setFilterSheetOpen] = useState(false);

  useEffect(() => {
    restoreCareersScrollPosition();
  }, []);

  // Fetch the complete localized list so partial matching does not depend on backend search rules.
  const jobsQuery = usePublicJobs();
  const jobsResult = jobsQuery.data;
  const loading = jobsQuery.isLoading || jobsQuery.isPending;

  const missing =
    !loading && jobsResult && !jobsResult.ok && isGenericUnavailableFailure(jobsResult.failureKind);

  const transportError =
    !loading &&
    jobsResult &&
    !jobsResult.ok &&
    !isGenericUnavailableFailure(jobsResult.failureKind);

  const ok = jobsResult?.ok === true;
  const fromCache = isServedFromCache(jobsResult);

  const allItems = useMemo(() => {
    if (!ok) return [];
    return sortJobsByNewest(buildCareersJobList(jobsResult.data, i18n.language));
  }, [i18n.language, ok, jobsResult]);

  const typeOptions = useMemo(() => jobTypeOptionsFromList(allItems), [allItems]);

  const queryMatchedItems = useMemo(
    () => filterJobsByQuery(allItems, search.query),
    [allItems, search.query],
  );

  const filteredItems = useMemo(
    () => filterJobsByType(queryMatchedItems, search.jobType),
    [queryMatchedItems, search.jobType],
  );

  const page = search.page ?? 1;
  const { visible, hasMore, total } = useMemo(
    () => paginateJobs(filteredItems, page, CAREERS_CLIENT_PAGE_SIZE),
    [filteredItems, page],
  );

  const activeFilterCount = search.jobType ? 1 : 0;
  const hasActiveQueryOrFilter = search.query !== undefined || search.jobType !== undefined;

  const updateSearch = useCallback(
    (next: CareersListSearch) => {
      void navigate({
        search: careersSearchToRouter(next),
        replace: true,
      });
    },
    [navigate],
  );

  useEffect(() => {
    const liveQuery = draftQuery.trim() || undefined;
    if (liveQuery === search.query) return undefined;

    const timeoutId = window.setTimeout(() => {
      updateSearch({ ...search, query: liveQuery, page: undefined });
    }, LIVE_SEARCH_DELAY_MS);

    return () => {
      window.clearTimeout(timeoutId);
    };
  }, [draftQuery, search, updateSearch]);

  const documentTitle = useMemo(() => {
    const pageTitle = missing ? t('routes.unavailable.title') : t('routes.careers.title');
    return `${pageTitle} · ${t('foundation.title')}`;
  }, [missing, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: t('routes.careers.intro'),
    noIndex: Boolean(missing),
  });

  return (
    <PageContainer
      className="careers-route"
      data-locale={i18n.language}
      data-route="careers"
      lang={i18n.language}
    >
      <header className="careers-route__header">
        <h1 className="type-headline-large" id="careers-title">
          {t('routes.careers.title')}
        </h1>
        <p className="type-body-large careers-route__intro">{t('routes.careers.intro')}</p>
      </header>

      <JobSearchField
        clearLabel={t('routes.careers.clearSearch')}
        label={t('routes.careers.searchLabel')}
        onChange={setDraftQuery}
        onClear={() => {
          setDraftQuery('');
          updateSearch({ ...search, query: undefined, page: undefined });
        }}
        onSubmit={(value) => {
          updateSearch({ ...search, query: value || undefined, page: undefined });
        }}
        placeholder={t('routes.careers.searchPlaceholder')}
        value={draftQuery}
      />

      {/* Q-004: supported filter chips from projection jobType values */}
      {typeOptions.length > 0 ? (
        <section
          aria-labelledby="careers-filters-heading"
          className="careers-route__filters"
          data-testid="careers-filters"
        >
          <div className="careers-route__filters-bar">
            <h2 className="type-title-small" id="careers-filters-heading">
              {t('routes.careers.filters')}
            </h2>
            <p className="type-label-medium">
              {t('routes.careers.filterActiveCount', { count: activeFilterCount })}
            </p>
            <button
              className="m3-button m3-button--text m3-state-layer"
              onClick={() => {
                setFilterSheetOpen(true);
              }}
              type="button"
            >
              {t('routes.careers.moreFilters')}
            </button>
          </div>
          <div
            className="careers-route__chip-row"
            role="group"
            aria-label={t('routes.careers.filters')}
          >
            {typeOptions.map((jobType) => (
              <Chip
                key={jobType}
                onClick={() => {
                  updateSearch({
                    ...search,
                    jobType: search.jobType === jobType ? undefined : jobType,
                    page: undefined,
                  });
                }}
                selected={search.jobType === jobType}
                variant="filter"
              >
                {jobTypeLabel(jobType, i18n.language)}
              </Chip>
            ))}
          </div>
          {hasActiveQueryOrFilter ? (
            <button
              className="m3-button m3-button--text m3-state-layer"
              data-testid="careers-reset"
              onClick={() => {
                setDraftQuery('');
                updateSearch({});
              }}
              type="button"
            >
              {t('routes.careers.reset')}
            </button>
          ) : null}
        </section>
      ) : null}

      <JobFilterSheet
        activeCountLabel={t('routes.careers.filterActiveCount', { count: activeFilterCount })}
        activeValues={search.jobType ? [search.jobType] : []}
        closeLabel={t('accessibility.close')}
        onClose={() => {
          setFilterSheetOpen(false);
        }}
        onReset={() => {
          updateSearch({ ...search, jobType: undefined, page: undefined });
        }}
        onToggle={(value) => {
          const jobType = value as NonNullable<CareersListSearch['jobType']>;
          updateSearch({
            ...search,
            jobType: search.jobType === jobType ? undefined : jobType,
            page: undefined,
          });
        }}
        open={filterSheetOpen}
        options={typeOptions.map((jobType) => ({
          value: jobType,
          label: jobTypeLabel(jobType, i18n.language) ?? jobType,
        }))}
        resetLabel={t('routes.careers.reset')}
        title={t('routes.careers.filters')}
      />

      {loading ? (
        <section
          aria-busy="true"
          aria-label={t('network.loading')}
          className="careers-route__list"
          data-testid="careers-loading"
        >
          <Skeleton variant="card" />
          <Skeleton variant="card" />
          <Skeleton variant="card" />
        </section>
      ) : null}

      {fromCache ? (
        <p className="careers-route__stale type-label-large" data-state="stale" role="status">
          {t('network.stale')}
        </p>
      ) : null}

      {missing ? (
        <StatePanel
          description={t('routes.unavailable.description')}
          title={t('routes.unavailable.title')}
          variant="unavailable"
        >
          <Link className="m3-button m3-button--tonal m3-state-layer" to="/">
            {t('routes.unavailable.action')}
          </Link>
        </StatePanel>
      ) : null}

      {transportError ? (
        <StatePanel
          description={t('network.error')}
          onRetry={() => {
            void jobsQuery.refetch();
          }}
          title={t('network.unavailable')}
          variant={jobsResult.failureKind === 'network-offline' ? 'offline' : 'error'}
        />
      ) : null}

      {/* Q-004 results summary — numeric count from list length (no page meta in OpenAPI) */}
      {ok && !loading ? (
        <p className="type-label-large careers-route__summary" data-testid="careers-summary">
          {hasActiveQueryOrFilter
            ? t('routes.careers.resultsCount', { count: total })
            : t('routes.careers.openRoles', { count: total })}
        </p>
      ) : null}

      {/* Q-007: no open roles */}
      {ok && !loading && allItems.length === 0 ? (
        <div data-testid="careers-empty">
          <StatePanel
            description={t('routes.careers.emptyDescription')}
            title={t('routes.careers.emptyTitle')}
            variant="empty"
          >
            <Link className="m3-button m3-button--tonal m3-state-layer" to="/about">
              {t('chrome.about')}
            </Link>
          </StatePanel>
        </div>
      ) : null}

      {/* Q-007: no filter match */}
      {ok && !loading && allItems.length > 0 && filteredItems.length === 0 ? (
        <div data-testid="careers-no-match">
          <StatePanel
            description={t('routes.careers.noMatchDescription')}
            title={t('routes.careers.noMatchTitle')}
            variant="empty"
          >
            <button
              className="m3-button m3-button--tonal m3-state-layer"
              onClick={() => {
                setDraftQuery('');
                updateSearch({});
              }}
              type="button"
            >
              {t('routes.careers.reset')}
            </button>
          </StatePanel>
        </div>
      ) : null}

      {ok && visible.length > 0 ? (
        <section
          aria-labelledby="careers-title"
          className="careers-route__list"
          data-job-count={visible.length}
          data-state-preserved="search-filter-page-scroll"
          data-testid="careers-list"
          onClickCapture={(event) => {
            const target = event.target;
            if (!(target instanceof Element)) return;
            if (target.closest('a[href*="/careers/"]')) {
              saveCareersScrollPosition();
            }
          }}
        >
          {visible.map((item) => (
            <JobCard
              applyLabel={t('routes.careers.apply')}
              contextLabel={item.contextLabel}
              job={item.job}
              jobTypeLabel={item.jobTypeLabel}
              key={item.id}
              locationLabel={item.locationLabel}
              showApply={item.showApply}
              status="OPEN"
              statusLabel={t('routes.careers.statusOpen')}
              viewLabel={t('routes.careers.viewRole')}
            />
          ))}
        </section>
      ) : null}

      {/* Q-007: load more (client window over fetched list) */}
      {ok && hasMore ? (
        <div className="careers-route__load-more">
          <button
            className="m3-button m3-button--tonal m3-state-layer"
            data-testid="careers-load-more"
            disabled={loading}
            onClick={() => {
              updateSearch({ ...search, page: page + 1 });
            }}
            type="button"
          >
            {t('routes.careers.loadMore')}
          </button>
        </div>
      ) : null}

      <footer className="careers-route__footer">
        {/* Q-014: compact access to the published applicant notice. */}
        <ApplicantPrivacyAccess presentation="button" />
        <Link className="m3-button m3-button--elevated m3-state-layer" to="/about">
          {t('chrome.about')}
        </Link>
      </footer>

      <div aria-hidden="true" data-jobs-source="list" data-openapi-query-fields="query" hidden />
    </PageContainer>
  );
}
