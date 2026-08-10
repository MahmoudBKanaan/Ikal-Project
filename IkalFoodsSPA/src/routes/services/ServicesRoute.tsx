import { CANONICAL_PAGE_SLUGS } from '@entities/content/page-slugs';
import { buildServicesProjection } from '@entities/content/services-projection';
import { usePublicPage } from '@entities/content/use-public-page';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { CTASection } from '@shared/ui/content/CTASection';
import { HeroSection } from '@shared/ui/content/HeroSection';
import { PublishedPageRenderer } from '@shared/ui/content/PublishedPageRenderer';
import { ServiceCard } from '@shared/ui/content/ServiceCard';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { Link } from '@tanstack/react-router';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';

import type { ServiceCardItem } from '@entities/content/services-projection';

function ServiceCardGrid({
  cards,
  testId,
}: {
  cards: readonly ServiceCardItem[];
  testId: string;
}) {
  // O-010: never render an empty grid container
  if (cards.length === 0) return null;
  return (
    <div className="services-route__card-grid" data-testid={testId}>
      {cards.map((card) => (
        <ServiceCard
          ctaLabel={card.ctaLabel}
          ctaTo={card.ctaTo}
          description={card.description}
          destinationUnavailable={card.destinationUnavailable}
          externalHref={card.externalHref}
          icon={card.icon}
          key={card.id}
          qualifier={card.qualifier}
          title={card.title}
        />
      ))}
    </div>
  );
}

/**
 * Services route: published Services page projection (O-005–O-013).
 */
export function ServicesRoute() {
  const { t, i18n } = useTranslation();
  const pageQuery = usePublicPage(CANONICAL_PAGE_SLUGS.services, 'services');
  const pageResult = pageQuery.data;
  const pageLoading = pageQuery.isLoading || pageQuery.isPending;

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
  const projection = pageOk ? buildServicesProjection(pageResult.data) : null;

  const documentTitle = useMemo(() => {
    const pageTitle =
      pageMissing
        ? t('routes.unavailable.title')
        : pageOk && pageResult.data.title
          ? pageResult.data.title
          : t('routes.services.title');
    return `${pageTitle} · ${t('foundation.title')}`;
  }, [pageMissing, pageOk, pageResult, t]);

  const documentDescription = useMemo(() => {
    if (pageMissing) return t('routes.unavailable.description');
    return projection?.hero?.proposition ?? t('routes.services.title');
  }, [pageMissing, projection?.hero?.proposition, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: documentDescription,
    noIndex: Boolean(pageMissing),
  });

  const careersAction: ServiceCardItem = {
    id: projection?.careersCard?.id ?? 'business-careers',
    title: projection?.careersCard?.title ?? t('chrome.careers'),
    description: projection?.careersCard?.description,
    qualifier: projection?.careersCard?.qualifier,
    icon: 'work',
    ctaLabel: projection?.careersCard?.ctaLabel ?? t('chrome.careers'),
    ctaTo: '/careers',
    brandSpecificChannel: false,
  };

  const contactAction: ServiceCardItem = {
    id: projection?.contactCard?.id ?? 'business-contact',
    title: projection?.contactCard?.title ?? t('chrome.contact'),
    description: projection?.contactCard?.description,
    qualifier: projection?.contactCard?.qualifier,
    icon: 'contact',
    ctaLabel: projection?.contactCard?.ctaLabel ?? t('chrome.contact'),
    ctaTo: '/contact',
    brandSpecificChannel: false,
  };

  return (
    <PageContainer
      className="services-route"
      data-locale={i18n.language}
      data-route="services"
      lang={i18n.language}
    >
      {pageLoading ? (
        <section
          aria-busy="true"
          aria-label={t('network.loading')}
          className="services-route__section"
        >
          <Skeleton className="services-route__hero-skeleton" height="12rem" variant="rectangular" />
          <div className="services-route__card-grid">
            <Skeleton variant="card" />
            <Skeleton variant="card" />
          </div>
        </section>
      ) : null}

      {pageFromCache ? (
        <p className="services-route__stale type-label-large" data-state="stale" role="status">
          {t('network.stale')}
        </p>
      ) : null}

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

      {pageOk && projection?.hero ? (
        <HeroSection
          headingLevel={1}
          mediaAlt={projection.hero.mediaAlt}
          mediaSrc={projection.hero.mediaSrc}
          primaryCta={projection.hero.primaryCta}
          proposition={projection.hero.proposition}
          title={projection.hero.title}
          titleId="services-hero-title"
        />
      ) : null}

      {pageOk && !projection?.hero && pageResult.data.title ? (
        <header className="services-route__title-only">
          <h1 className="type-headline-large" id="services-hero-title">
            {pageResult.data.title}
          </h1>
        </header>
      ) : null}

      {/* O-010: optional physical channels — omit section entirely when empty */}
      {projection && projection.serviceCards.length > 0 ? (
        <section
          aria-labelledby="services-channels-heading"
          className="services-route__section"
          data-testid="services-physical"
        >
          <h2 className="type-headline-small" id="services-channels-heading">
            {t('routes.services.physicalChannels')}
          </h2>
          <ServiceCardGrid cards={projection.serviceCards} testId="services-card-grid" />
        </section>
      ) : null}

      {/* O-010: digital section only when guidance or cards exist */}
      {projection &&
      (projection.digitalChannels.length > 0 || projection.digitalGuidance) ? (
        <section
          aria-labelledby="services-digital-heading"
          className="services-route__section"
          data-brand-universal="false"
          data-testid="services-digital"
        >
          <h2 className="type-headline-small" id="services-digital-heading">
            {t('routes.services.digitalChannels')}
          </h2>
          {projection.digitalGuidance ? (
            <p className="type-body-large services-route__digital-guidance">
              {projection.digitalGuidance}
            </p>
          ) : null}
          <ServiceCardGrid cards={projection.digitalChannels} testId="services-digital-grid" />
        </section>
      ) : null}

      {/* O-008: Careers and Contact as separate business actions (always when page OK) */}
      {pageOk ? (
        <section
          aria-labelledby="services-business-actions-heading"
          className="services-route__section services-route__business-actions"
          data-testid="services-business-actions"
        >
          <h2 className="type-headline-small" id="services-business-actions-heading">
            {t('routes.services.businessActions')}
          </h2>
          <div className="services-route__business-grid">
            <ServiceCard
              businessAction="careers"
              ctaLabel={careersAction.ctaLabel}
              ctaTo="/careers"
              description={careersAction.description}
              icon="work"
              qualifier={careersAction.qualifier}
              title={careersAction.title}
            />
            <ServiceCard
              businessAction="contact"
              ctaLabel={contactAction.ctaLabel}
              ctaTo="/contact"
              description={contactAction.description}
              icon="contact"
              qualifier={contactAction.qualifier}
              title={contactAction.title}
            />
          </div>
        </section>
      ) : null}

      {projection && projection.principles.length > 0 ? (
        <section
          aria-labelledby="services-principles-heading"
          className="services-route__section"
          data-testid="services-principles"
        >
          <h2 className="type-headline-small" id="services-principles-heading">
            {t('routes.services.principles')}
          </h2>
          <ServiceCardGrid cards={projection.principles} testId="services-principles-grid" />
        </section>
      ) : null}

      {projection && projection.remainingBlocks.length > 0 ? (
        <PublishedPageRenderer
          baseHeadingLevel={2}
          page={{
            ...projection.page,
            contentBlocks: [...projection.remainingBlocks],
          }}
        />
      ) : null}

      {/* O-009 marker for tests */}
      {projection?.restrictedClaimsSuppressed ? (
        <div aria-hidden="true" data-restricted-claims="suppressed" hidden />
      ) : (
        <div aria-hidden="true" data-restricted-claims="absent" hidden />
      )}

      {pageOk && projection?.closingCta ? (
        <CTASection
          actionLabel={projection.closingCta.actionLabel}
          actionTo={projection.closingCta.actionTo}
          description={projection.closingCta.description}
          title={projection.closingCta.title}
          variant="primary"
        />
      ) : null}
    </PageContainer>
  );
}
