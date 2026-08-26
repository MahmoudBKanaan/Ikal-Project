/**
 * FAQ route (T-011–T-014): published page slug `faq` via getPage.
 * States: loading, empty search, malformed anchor, retry, unavailable, offline.
 */

import { CANONICAL_PAGE_SLUGS } from '@entities/content/page-slugs';
import { usePublicPage } from '@entities/content/use-public-page';
import { buildFaqProjection, filterFaqItems } from '@entities/faq/faq-projection';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { FAQAccordion } from '@shared/ui/faq/FAQAccordion';
import { FAQSearch } from '@shared/ui/faq/FAQSearch';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { Link, useRouterState } from '@tanstack/react-router';
import { useEffect, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';

export function FaqRoute() {
  const { t, i18n } = useTranslation();
  const hash = useRouterState({ select: (state) => state.location.hash });
  const [query, setQuery] = useState('');
  const [categoryFilter, setCategoryFilter] = useState<string | null>(null);
  const [userExpandedIds, setUserExpandedIds] = useState<readonly string[]>([]);

  const pageQuery = usePublicPage(CANONICAL_PAGE_SLUGS.faq, 'faq');
  const pageResult = pageQuery.data;
  const loading = pageQuery.isLoading || pageQuery.isPending;
  const fromCache = isServedFromCache(pageResult);

  const missing =
    !loading && pageResult && !pageResult.ok && isGenericUnavailableFailure(pageResult.failureKind);
  const transportError =
    !loading &&
    pageResult &&
    !pageResult.ok &&
    !isGenericUnavailableFailure(pageResult.failureKind);
  const pageOk = pageResult?.ok === true;

  const projection = useMemo(() => {
    if (!pageOk) return null;
    return buildFaqProjection(pageResult.data);
  }, [pageOk, pageResult]);

  // T-013: page OK but no parseable Q&A ⇒ unavailable projection (not fabricated content).
  const unavailableProjection = pageOk && !loading && projection === null;
  const showUnavailable = Boolean(missing) || unavailableProjection;

  const documentTitle = useMemo(() => {
    const title = showUnavailable
      ? t('routes.unavailable.title')
      : (projection?.pageTitle ?? t('routes.faq.title'));
    return `${title} · ${t('foundation.title')}`;
  }, [showUnavailable, projection?.pageTitle, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: projection?.intro ?? t('routes.faq.title'),
    // T-016: noindex missing / unavailable FAQ projections
    noIndex: !loading && showUnavailable,
  });

  const hashId = hash.replace(/^#/u, '').trim();
  const hashMatched = Boolean(hashId && projection?.allItems.some((item) => item.id === hashId));
  // T-013: malformed anchor when hash present but no matching FAQ id
  const malformedAnchor = Boolean(hashId) && Boolean(projection) && !hashMatched;

  const expandedIds = useMemo(() => {
    if (!hashMatched || !hashId) return userExpandedIds;
    return userExpandedIds.includes(hashId) ? userExpandedIds : [...userExpandedIds, hashId];
  }, [hashId, hashMatched, userExpandedIds]);

  useEffect(() => {
    if (!hashMatched || !hashId) return;
    const target = globalThis.document.getElementById(hashId);
    if (!target) return;
    if (!target.hasAttribute('tabindex')) target.setAttribute('tabindex', '-1');
    target.scrollIntoView({ block: 'start', behavior: 'smooth' });
    target.focus({ preventScroll: true });
  }, [hashId, hashMatched]);

  const visibleItems = useMemo(() => {
    if (!projection) return [];
    let source = projection.allItems;
    if (categoryFilter === 'featured') {
      source = projection.featured;
    } else if (categoryFilter) {
      source = projection.allItems.filter(
        (item) => item.category?.toLowerCase() === categoryFilter.toLowerCase(),
      );
    }
    return filterFaqItems(source, query, null);
  }, [categoryFilter, projection, query]);

  const emptyResults = Boolean(
    projection && projection.allItems.length > 0 && visibleItems.length === 0,
  );

  return (
    <PageContainer
      className="faq-route"
      data-locale={i18n.language}
      data-route="faq"
      lang={i18n.language}
    >
      {/* T-013: loading */}
      {loading ? (
        <section aria-busy="true" aria-label={t('network.loading')} data-testid="faq-loading">
          <Skeleton height="4rem" variant="rectangular" />
          <Skeleton height="10rem" variant="rectangular" />
        </section>
      ) : null}

      {/* T-013: offline current / stale cache */}
      {fromCache && projection ? (
        <p
          className="faq-route__stale type-label-large"
          data-state="stale"
          data-testid="faq-offline-stale"
          role="status"
        >
          {t('network.stale')}
        </p>
      ) : null}

      {/* T-013: malformed anchor */}
      {malformedAnchor ? (
        <p
          className="faq-route__anchor-warning type-body-medium"
          data-testid="faq-malformed-anchor"
          role="status"
        >
          {t('routes.faq.malformedAnchor')}
        </p>
      ) : null}

      {/* T-013 / T-015: unavailable projection or missing page — generic copy */}
      {showUnavailable ? (
        <StatePanel
          description={t('routes.unavailable.description')}
          title={t('routes.unavailable.title')}
          variant="unavailable"
        >
          <Link
            className="m3-button m3-button--tonal m3-state-layer"
            data-testid="faq-unavailable"
            to="/contact"
          >
            {t('routes.faq.contactCta')}
          </Link>
        </StatePanel>
      ) : null}

      {/* T-013: retry / offline transport */}
      {transportError ? (
        <StatePanel
          description={t('network.error')}
          onRetry={() => {
            void pageQuery.refetch();
          }}
          title={t('network.unavailable')}
          variant={pageResult.failureKind === 'network-offline' ? 'offline' : 'error'}
        >
          <span data-testid="faq-transport-error" hidden />
        </StatePanel>
      ) : null}

      {projection ? (
        <>
          <header className="faq-route__header">
            <h1 className="type-headline-large" id="faq-title">
              {projection.pageTitle}
            </h1>
            {projection.intro ? (
              <p className="type-body-large faq-route__intro">{projection.intro}</p>
            ) : null}
          </header>

          <FAQSearch
            clearLabel={t('routes.faq.clearSearch')}
            label={t('routes.faq.searchLabel')}
            onChange={setQuery}
            onClear={() => {
              setQuery('');
            }}
            placeholder={t('routes.faq.searchPlaceholder')}
            value={query}
          />

          <div className="faq-route__filters" data-testid="faq-categories">
            <button
              className="m3-button m3-button--tonal m3-state-layer"
              data-active={categoryFilter === null ? true : undefined}
              onClick={() => {
                setCategoryFilter(null);
              }}
              type="button"
            >
              {t('routes.faq.allCategories')}
            </button>
            {projection.featured.length > 0 ? (
              <button
                className="m3-button m3-button--tonal m3-state-layer"
                data-active={categoryFilter === 'featured' ? true : undefined}
                onClick={() => {
                  setCategoryFilter('featured');
                }}
                type="button"
              >
                {t('routes.faq.featured')}
              </button>
            ) : null}
            {projection.categories.map((category) => (
              <button
                className="m3-button m3-button--tonal m3-state-layer"
                data-active={categoryFilter === category.label ? true : undefined}
                key={category.id}
                onClick={() => {
                  setCategoryFilter(category.label);
                }}
                type="button"
              >
                {category.label}
              </button>
            ))}
          </div>

          {projection.featured.length > 0 && categoryFilter === null && !query.trim() ? (
            <section
              aria-labelledby="faq-featured-heading"
              className="faq-route__featured"
              data-testid="faq-featured"
            >
              <h2 className="type-title-large" id="faq-featured-heading">
                {t('routes.faq.featured')}
              </h2>
              <FAQAccordion
                expandedIds={expandedIds}
                items={projection.featured}
                onExpandedChange={setUserExpandedIds}
              />
            </section>
          ) : null}

          {/* T-013: no results */}
          {emptyResults ? (
            <StatePanel
              description={t('routes.faq.noMatchDescription')}
              title={t('routes.faq.noMatchTitle')}
              variant="empty"
            >
              <span data-testid="faq-no-results" hidden />
            </StatePanel>
          ) : (
            <section aria-labelledby="faq-results-heading" data-testid="faq-results">
              <h2 className="type-title-large" id="faq-results-heading">
                {t('routes.faq.resultsHeading')}
              </h2>
              <FAQAccordion
                expandedIds={expandedIds}
                items={visibleItems}
                onExpandedChange={setUserExpandedIds}
              />
            </section>
          )}

          <aside className="faq-route__contact m3-surface-tone m3-surface-tone--container-low">
            <p className="type-title-small">
              {projection.contactCta?.label ?? t('routes.faq.contactPrompt')}
            </p>
            <Link
              className="m3-button m3-button--filled m3-state-layer"
              data-testid="faq-contact-cta"
              to="/contact"
            >
              {t('routes.faq.contactCta')}
            </Link>
          </aside>
        </>
      ) : null}

      {!loading ? (
        <nav
          aria-label={t('routes.faq.legalLinksLabel')}
          className="faq-route__legal-links m3-surface-tone m3-surface-tone--container-low"
          data-testid="faq-legal-links"
        >
          <Link className="m3-button m3-button--tonal m3-state-layer" to="/privacy">
            {t('routes.privacy.title')}
          </Link>
          <Link className="m3-button m3-button--tonal m3-state-layer" to="/terms">
            {t('routes.terms.title')}
          </Link>
        </nav>
      ) : null}
    </PageContainer>
  );
}
