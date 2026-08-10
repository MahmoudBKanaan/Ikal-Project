import {
  buildBrandListItems,
  filterBrandListItems,
  formatBrandFilterLabel,
  getBrandFilterOptions,
  type BrandListFilters,
} from '@entities/brand/brand-list-model';
import {
  brandsSearchFromFilters,
  filtersFromBrandsSearch,
  parseBrandsSearch,
  restoreBrandsScrollPosition,
  saveBrandsScrollPosition,
} from '@entities/brand/brands-list-state';
import { usePublicBrands } from '@entities/brand/use-public-brands';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { Chip } from '@shared/ui/Chip/Chip';
import { BrandCard } from '@shared/ui/content/BrandCard';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { getRouteApi, Link } from '@tanstack/react-router';
import { useEffect, useMemo } from 'react';
import { useTranslation } from 'react-i18next';

const brandsRouteApi = getRouteApi('/brands');

/**
 * Brands portfolio: active brands from GET /api/v1/public/brands (P-001–P-015).
 * Filters live in URL search; scroll restores when returning from Brand Detail (P-014).
 */
export function BrandsRoute() {
  const { t, i18n } = useTranslation();
  const rawSearch = brandsRouteApi.useSearch();
  const navigate = brandsRouteApi.useNavigate();
  const brandsQuery = usePublicBrands('brands');
  const brandsResult = brandsQuery.data;
  const loading = brandsQuery.isLoading || brandsQuery.isPending;

  const search = useMemo(
    () => parseBrandsSearch(rawSearch as Record<string, unknown>),
    [rawSearch],
  );

  const filters: BrandListFilters = useMemo(
    () => filtersFromBrandsSearch(search),
    [search],
  );

  useEffect(() => {
    restoreBrandsScrollPosition();
  }, []);

  const missing =
    !loading &&
    brandsResult &&
    !brandsResult.ok &&
    isGenericUnavailableFailure(brandsResult.failureKind);

  const transportError =
    !loading &&
    brandsResult &&
    !brandsResult.ok &&
    !isGenericUnavailableFailure(brandsResult.failureKind);

  const ok = brandsResult?.ok === true;
  const fromCache = isServedFromCache(brandsResult);

  const items = useMemo(
    () => (ok ? buildBrandListItems(brandsResult.data) : []),
    [ok, brandsResult],
  );

  const filterOptions = useMemo(
    () => getBrandFilterOptions(ok ? brandsResult.data : []),
    [ok, brandsResult],
  );

  const filteredItems = useMemo(
    () => filterBrandListItems(items, filters),
    [items, filters],
  );

  const activeFilterCount =
    (filters.brandType ? 1 : 0) + (filters.positioning ? 1 : 0);

  const documentTitle = useMemo(() => {
    const pageTitle = missing ? t('routes.unavailable.title') : t('routes.brands.title');
    return `${pageTitle} · ${t('foundation.title')}`;
  }, [missing, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: t('routes.brands.title'),
    noIndex: Boolean(missing),
  });

  const setFilters = (next: BrandListFilters) => {
    const searchNext = brandsSearchFromFilters(next);
    void navigate({
      search: {
        type: searchNext.type,
        positioning: searchNext.positioning,
      },
      replace: true,
    });
  };

  const resetFilters = () => {
    setFilters({});
  };

  const handleNavigateToDetail = () => {
    saveBrandsScrollPosition();
  };

  return (
    <PageContainer
      className="brands-route"
      data-locale={i18n.language}
      data-route="brands"
      lang={i18n.language}
    >
      <header className="brands-route__header">
        <h1 className="type-headline-large" id="brands-title">
          {t('routes.brands.title')}
        </h1>
        {ok ? (
          <p className="type-label-large brands-route__count" data-testid="brands-count">
            {t('routes.brands.activeCount', { count: items.length })}
          </p>
        ) : null}
      </header>

      {loading ? (
        <section
          aria-busy="true"
          aria-label={t('network.loading')}
          className="brands-route__grid"
          data-testid="brands-loading"
        >
          <Skeleton variant="card" />
          <Skeleton variant="card" />
          <Skeleton variant="card" />
        </section>
      ) : null}

      {fromCache ? (
        <p className="brands-route__stale type-label-large" data-state="stale" role="status">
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
            void brandsQuery.refetch();
          }}
          title={t('network.unavailable')}
          variant={brandsResult.failureKind === 'network-offline' ? 'offline' : 'error'}
        />
      ) : null}

      {ok && filterOptions.enabled ? (
        <section
          aria-labelledby="brands-filters-heading"
          className="brands-route__filters"
          data-testid="brands-filters"
        >
          <h2 className="type-title-medium" id="brands-filters-heading">
            {t('routes.brands.filters')}
          </h2>
          <p className="type-label-medium brands-route__filter-count">
            {t('routes.brands.filterActiveCount', { count: activeFilterCount })}
          </p>
          {filterOptions.brandTypes.length > 1 ? (
            <div
              aria-label={t('routes.brands.filterType')}
              className="brands-route__chip-row"
              role="group"
            >
              {filterOptions.brandTypes.map((type) => (
                <Chip
                  key={type}
                  onClick={() => {
                    setFilters({
                      ...filters,
                      brandType: filters.brandType === type ? undefined : type,
                    });
                  }}
                  selected={filters.brandType === type}
                  variant="filter"
                >
                  {formatBrandFilterLabel(type)}
                </Chip>
              ))}
            </div>
          ) : null}
          {filterOptions.positionings.length > 1 ? (
            <div
              aria-label={t('routes.brands.filterPositioning')}
              className="brands-route__chip-row"
              role="group"
            >
              {filterOptions.positionings.map((positioning) => (
                <Chip
                  key={positioning}
                  onClick={() => {
                    setFilters({
                      ...filters,
                      positioning: filters.positioning === positioning ? undefined : positioning,
                    });
                  }}
                  selected={filters.positioning === positioning}
                  variant="filter"
                >
                  {formatBrandFilterLabel(positioning)}
                </Chip>
              ))}
            </div>
          ) : null}
          {activeFilterCount > 0 ? (
            <button
              className="m3-button m3-button--text m3-state-layer"
              onClick={resetFilters}
              type="button"
            >
              {t('routes.brands.resetFilters')}
            </button>
          ) : null}
        </section>
      ) : null}

      {ok && items.length === 0 ? (
        <div data-testid="brands-empty">
          <StatePanel
            description={t('routes.brands.emptyDescription')}
            title={t('routes.brands.emptyTitle')}
            variant="empty"
          >
            <Link className="m3-button m3-button--filled m3-state-layer" to="/contact">
              {t('chrome.contact')}
            </Link>
          </StatePanel>
        </div>
      ) : null}

      {ok && items.length > 0 && filteredItems.length === 0 ? (
        <div data-testid="brands-no-filter-match">
          <StatePanel
            description={t('routes.brands.noMatchDescription')}
            title={t('routes.brands.noMatchTitle')}
            variant="empty"
          >
            <button
              className="m3-button m3-button--tonal m3-state-layer"
              onClick={resetFilters}
              type="button"
            >
              {t('routes.brands.resetFilters')}
            </button>
          </StatePanel>
        </div>
      ) : null}

      {ok && filteredItems.length > 0 ? (
        <section
          aria-labelledby="brands-title"
          className="brands-route__grid"
          data-brand-count={filteredItems.length}
          data-testid="brands-grid"
          onClickCapture={(event) => {
            const target = event.target;
            if (!(target instanceof Element)) return;
            const anchor = target.closest('a[href*="/brands/"]');
            if (anchor) handleNavigateToDetail();
          }}
        >
          {filteredItems.map((item) => (
            <BrandCard
              actionLabel={t('routes.brands.viewBrand')}
              brand={item}
              key={item.id}
            />
          ))}
        </section>
      ) : null}

      <div
        aria-hidden="true"
        data-brands-dynamic="true"
        data-brands-source="listBrands"
        data-state-preserved="search-and-scroll"
        hidden
      />
    </PageContainer>
  );
}
