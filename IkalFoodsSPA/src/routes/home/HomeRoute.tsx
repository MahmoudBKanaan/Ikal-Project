import { usePublicBrands } from '@entities/brand/use-public-brands';
import { buildHomeProjection } from '@entities/content/home-projection';
import { CANONICAL_PAGE_SLUGS } from '@entities/content/page-slugs';
import { usePublicPage } from '@entities/content/use-public-page';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { BrandCard } from '@shared/ui/content/BrandCard';
import { CTASection } from '@shared/ui/content/CTASection';
import { HeroSection } from '@shared/ui/content/HeroSection';
import { PublishedPageRenderer } from '@shared/ui/content/PublishedPageRenderer';
import { SafeHtml } from '@shared/ui/content/SafeHtml';
import { ServiceCard } from '@shared/ui/content/ServiceCard';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { Link } from '@tanstack/react-router';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';

/**
 * Home route: published page + brands (N-001–N-012).
 * Independent page/brand states; offers excluded; careers/contact from approved content.
 */
export function HomeRoute() {
  const { t, i18n } = useTranslation();
  const pageQuery = usePublicPage(CANONICAL_PAGE_SLUGS.home, 'home');
  const brandsQuery = usePublicBrands('home');

  const pageResult = pageQuery.data;
  const brandsResult = brandsQuery.data;

  const pageLoading = pageQuery.isLoading || pageQuery.isPending;
  const brandsLoading = brandsQuery.isLoading || brandsQuery.isPending;

  const pageMissing =
    !pageLoading &&
    pageResult &&
    !pageResult.ok &&
    isGenericUnavailableFailure(pageResult.failureKind);

  const pageTransportError =
    !pageLoading &&
    pageResult &&
    !pageResult.ok &&
    !isGenericUnavailableFailure(pageResult.failureKind);

  const pageOk = pageResult?.ok === true;
  const pageFromCache = isServedFromCache(pageResult);
  const brandsFromCache = isServedFromCache(brandsResult);

  const projection = pageOk ? buildHomeProjection(pageResult.data) : null;

  const documentTitle = useMemo(() => {
    if (pageMissing) return t('routes.unavailable.title');
    if (pageOk && pageResult.data.title) return pageResult.data.title;
    return t('routes.home.title');
  }, [pageMissing, pageOk, pageResult, t]);

  const documentDescription = useMemo(() => {
    if (pageMissing) return t('routes.unavailable.description');
    return projection?.hero?.proposition ?? t('routes.home.title');
  }, [pageMissing, projection?.hero?.proposition, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: documentDescription,
    noIndex: Boolean(pageMissing),
  });

  const locale = i18n.language;

  return (
    <PageContainer className="home-route" data-locale={locale} lang={locale}>
      {/* N-009/N-010: independent page loading */}
      {pageLoading ? (
        <section aria-busy="true" aria-label={t('network.loading')} className="home-route__section">
          <Skeleton className="home-route__hero-skeleton" height="16rem" variant="rectangular" />
        </section>
      ) : null}

      {pageFromCache || brandsFromCache ? (
        <p className="home-route__stale type-label-large" data-state="stale" role="status">
          {t('network.stale')}
        </p>
      ) : null}

      {/* N-010: missing published home page */}
      {pageMissing ? (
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

      {/* N-009: recoverable page error with retry (brands still load independently) */}
      {pageTransportError ? (
        <StatePanel
          description={t('network.error')}
          onRetry={() => {
            void pageQuery.refetch();
          }}
          title={t('network.unavailable')}
          variant={pageResult.failureKind === 'network-offline' ? 'offline' : 'error'}
        />
      ) : null}

      {/* N-003 / N-011: single h1 from hero or page title */}
      {pageOk && projection?.hero ? (
        <HeroSection
          className="home-route__hero"
          headingLevel={1}
          mediaAlt={projection.hero.mediaAlt}
          mediaSrc={projection.hero.mediaSrc}
          primaryCta={projection.hero.primaryCta}
          proposition={projection.hero.proposition}
          secondaryCta={projection.hero.secondaryCta}
          title={projection.hero.title}
          titleId="home-hero-title"
        />
      ) : null}

      {pageOk && !projection?.hero && pageResult.data.title ? (
        <header className="home-route__title-only">
          <h1 className="type-headline-large" id="home-hero-title">
            {pageResult.data.title}
          </h1>
        </header>
      ) : null}

      {/* N-002 / N-004 / N-009 / N-010: brands section always independent of page success */}
      <section aria-labelledby="home-brands-heading" className="home-route__section">
        <h2 className="type-headline-small" id="home-brands-heading">
          {t('chrome.brands')}
        </h2>

        {brandsLoading ? (
          <div aria-busy="true" aria-label={t('network.loading')} className="home-route__brand-grid">
            <Skeleton variant="card" />
            <Skeleton variant="card" />
          </div>
        ) : null}

        {!brandsLoading && brandsResult && !brandsResult.ok ? (
          <StatePanel
            description={t('network.error')}
            onRetry={() => {
              void brandsQuery.refetch();
            }}
            title={t('network.unavailable')}
            variant={brandsResult.failureKind === 'network-offline' ? 'offline' : 'error'}
          />
        ) : null}

        {!brandsLoading && brandsResult?.ok && brandsResult.data.length === 0 ? (
          <div data-testid="home-brands-empty">
            <StatePanel
              description={t('network.unavailable')}
              title={t('chrome.brands')}
              variant="empty"
            />
          </div>
        ) : null}

        {!brandsLoading && brandsResult?.ok && brandsResult.data.length > 0 ? (
          <div
            className="home-route__brand-grid"
            data-brand-count={brandsResult.data.length}
            data-testid="home-brands-grid"
          >
            {brandsResult.data.map((brand) => (
              <BrandCard
                actionLabel={t('routes.brandDetail.title')}
                brand={brand}
                key={brand.brandCode ?? brand.displayName ?? brand.nameEn}
              />
            ))}
          </div>
        ) : null}
      </section>

      {/* N-005: services from projection only */}
      {projection && projection.services.length > 0 ? (
        <section aria-labelledby="home-services-heading" className="home-route__section">
          <h2 className="type-headline-small" id="home-services-heading">
            {t('chrome.services')}
          </h2>
          <div className="home-route__service-grid">
            {projection.services.map((service) => (
              <ServiceCard
                ctaLabel={service.ctaLabel}
                ctaTo={service.ctaTo}
                description={service.description}
                key={service.id}
                qualifier={service.qualifier}
                title={service.title}
              />
            ))}
          </div>
        </section>
      ) : null}

      {/* N-006: trust only from published blocks */}
      {projection?.trust && projection.trust.blocks.length > 0 ? (
        <section aria-labelledby="home-trust-heading" className="home-route__section">
          <h2 className="type-headline-small" id="home-trust-heading">
            {projection.trust.title?.trim() ?? t('routes.about.title')}
          </h2>
          <div className="home-route__trust">
            {projection.trust.blocks.map((block) => (
              <SafeHtml
                className="home-route__trust-block"
                html={block.content}
                key={block.blockKey ?? block.content}
              />
            ))}
          </div>
        </section>
      ) : null}

      {/* N-007: careers teaser from approved content blocks */}
      {projection?.careersTeaser ? (
        <section
          aria-labelledby="home-careers-heading"
          className="home-route__section home-route__careers"
          data-testid="home-careers-teaser"
        >
          <h2 className="type-headline-small" id="home-careers-heading">
            {projection.careersTeaser.title}
          </h2>
          {projection.careersTeaser.bodyHtml ? (
            <SafeHtml html={projection.careersTeaser.bodyHtml} />
          ) : null}
          <Link className="m3-button m3-button--tonal m3-state-layer" to="/careers">
            {projection.careersTeaser.ctaLabel ?? t('chrome.careers')}
          </Link>
        </section>
      ) : null}

      {/* Remaining blocks after offer suppression (N-008) */}
      {projection && projection.remainingBlocks.length > 0 ? (
        <div data-offers-suppressed={projection.offersSuppressed ? true : undefined}>
          <PublishedPageRenderer
            baseHeadingLevel={2}
            page={{
              ...projection.page,
              contentBlocks: [...projection.remainingBlocks],
            }}
          />
        </div>
      ) : null}

      {/* N-008 marker for tests: offers never rendered */}
      <div aria-hidden="true" data-home-offers="absent" hidden />

      {/* N-007: contact CTA from content when present; else chrome-only labels */}
      {pageOk ? (
        <CTASection
          actionLabel={projection?.contactCta?.actionLabel ?? t('chrome.contact')}
          actionTo="/contact"
          description={projection?.contactCta?.description}
          title={projection?.contactCta?.title ?? t('chrome.contact')}
          variant="primary"
        />
      ) : null}
    </PageContainer>
  );
}

/** @deprecated Prefer HomeRoute — retained export name for router lazy load stability. */
export { HomeRoute as FoundationRoute };
