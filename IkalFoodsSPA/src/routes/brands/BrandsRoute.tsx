import { buildBrandListItems } from '@entities/brand/brand-list-model';
import {
  restoreBrandsScrollPosition,
  saveBrandsScrollPosition,
} from '@entities/brand/brands-list-state';
import { usePublicBrands } from '@entities/brand/use-public-brands';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { BrandCard } from '@shared/ui/content/BrandCard';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { Link } from '@tanstack/react-router';
import { useEffect, useMemo } from 'react';
import { useTranslation } from 'react-i18next';

/**
 * Brands portfolio: active brands from GET /api/v1/public/brands (P-001–P-015).
 * Scroll restores when returning from Brand Detail (P-014).
 */
export function BrandsRoute() {
  const { t, i18n } = useTranslation();
  const brandsQuery = usePublicBrands('brands');
  const brandsResult = brandsQuery.data;
  const loading = brandsQuery.isLoading || brandsQuery.isPending;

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

  const documentTitle = useMemo(() => {
    const pageTitle = missing ? t('routes.unavailable.title') : t('routes.brands.title');
    return `${pageTitle} · ${t('foundation.title')}`;
  }, [missing, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: t('routes.brands.title'),
    noIndex: Boolean(missing),
  });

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

      {ok && items.length > 0 ? (
        <section
          aria-labelledby="brands-title"
          className="brands-route__grid"
          data-brand-count={items.length}
          data-testid="brands-grid"
          onClickCapture={(event) => {
            const target = event.target;
            if (!(target instanceof Element)) return;
            const anchor = target.closest('a[href*="/brands/"]');
            if (anchor) handleNavigateToDetail();
          }}
        >
          {items.map((item) => (
            <BrandCard
              actionLabel={t('routes.brands.viewBrand')}
              brand={item}
              imageSrc={item.imageSrc}
              key={item.id}
            />
          ))}
        </section>
      ) : null}

      <div
        aria-hidden="true"
        data-brands-dynamic="true"
        data-brands-source="listBrands"
        data-state-preserved="scroll"
        hidden
      />
    </PageContainer>
  );
}
