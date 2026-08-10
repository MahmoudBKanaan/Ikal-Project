import { buildAboutProjection } from '@entities/content/about-projection';
import { CANONICAL_PAGE_SLUGS } from '@entities/content/page-slugs';
import { usePublicPage } from '@entities/content/use-public-page';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { CTASection } from '@shared/ui/content/CTASection';
import { HeroSection } from '@shared/ui/content/HeroSection';
import { PublishedPageRenderer } from '@shared/ui/content/PublishedPageRenderer';
import { SafeHtml } from '@shared/ui/content/SafeHtml';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { Timeline } from '@shared/ui/content/Timeline';
import { ValueCard } from '@shared/ui/content/ValueCard';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { Link } from '@tanstack/react-router';
import { useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';

import type { AboutSectionView } from '@entities/content/about-projection';

function AboutSectionBlock({
  headingId,
  section,
  testId,
}: {
  headingId: string;
  section: AboutSectionView;
  testId: string;
}) {
  const [mediaFailed, setMediaFailed] = useState(false);
  const showMedia = Boolean(section.mediaSrc) && !mediaFailed;

  return (
    <section
      aria-labelledby={section.title ? headingId : undefined}
      className="about-route__section"
      data-testid={testId}
    >
      {section.title ? (
        <h2 className="type-headline-small" id={headingId}>
          {section.title}
        </h2>
      ) : null}
      {showMedia ? (
        <div className="about-route__media" data-media-fallback={undefined}>
          <img
            alt={section.mediaAlt ?? ''}
            className="about-route__image"
            decoding="async"
            loading="lazy"
            onError={() => {
              setMediaFailed(true);
            }}
            src={section.mediaSrc}
          />
        </div>
      ) : null}
      {mediaFailed ? (
        <div aria-hidden="true" className="about-route__media-fallback" data-media-fallback="true" />
      ) : null}
      {section.bodyHtml ? (
        section.bodyHtml.includes('<') ? (
          <SafeHtml html={section.bodyHtml} />
        ) : (
          <p className="type-body-large about-route__prose">{section.bodyHtml}</p>
        )
      ) : null}
    </section>
  );
}

/**
 * About route: published About page projection (O-001–O-004).
 * No invented founders, metrics, awards, or dates.
 */
export function AboutRoute() {
  const { t, i18n } = useTranslation();
  const pageQuery = usePublicPage(CANONICAL_PAGE_SLUGS.about, 'about');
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
  const projection = pageOk ? buildAboutProjection(pageResult.data) : null;

  const documentTitle = useMemo(() => {
    const pageTitle = pageMissing
      ? t('routes.unavailable.title')
      : pageOk && pageResult.data.title
        ? pageResult.data.title
        : t('routes.about.title');
    return `${pageTitle} · ${t('foundation.title')}`;
  }, [pageMissing, pageOk, pageResult, t]);

  const documentDescription = useMemo(() => {
    if (pageMissing) return t('routes.unavailable.description');
    return projection?.hero?.proposition ?? t('routes.about.title');
  }, [pageMissing, projection?.hero?.proposition, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: documentDescription,
    noIndex: Boolean(pageMissing),
  });

  return (
    <PageContainer
      className="about-route"
      data-locale={i18n.language}
      data-route="about"
      lang={i18n.language}
    >
      {pageLoading ? (
        <section aria-busy="true" aria-label={t('network.loading')} className="about-route__section">
          <Skeleton className="about-route__hero-skeleton" height="14rem" variant="rectangular" />
          <Skeleton height="6rem" variant="rectangular" />
        </section>
      ) : null}

      {pageFromCache ? (
        <p className="about-route__stale type-label-large" data-state="stale" role="status">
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
          titleId="about-hero-title"
        />
      ) : null}

      {pageOk && !projection?.hero && pageResult.data.title ? (
        <header className="about-route__title-only">
          <h1 className="type-headline-large" id="about-hero-title">
            {pageResult.data.title}
          </h1>
        </header>
      ) : null}

      {projection?.originStory ? (
        <AboutSectionBlock
          headingId="about-origin-heading"
          section={projection.originStory}
          testId="about-origin"
        />
      ) : null}

      {projection?.mission ? (
        <AboutSectionBlock
          headingId="about-mission-heading"
          section={projection.mission}
          testId="about-mission"
        />
      ) : null}

      {projection?.promise ? (
        <AboutSectionBlock
          headingId="about-promise-heading"
          section={projection.promise}
          testId="about-promise"
        />
      ) : null}

      {projection?.multiBrandStrategy ? (
        <AboutSectionBlock
          headingId="about-strategy-heading"
          section={projection.multiBrandStrategy}
          testId="about-strategy"
        />
      ) : null}

      {projection && projection.timeline.length > 0 ? (
        <section
          aria-labelledby="about-timeline-heading"
          className="about-route__section"
          data-testid="about-timeline"
        >
          <h2 className="type-headline-small" id="about-timeline-heading">
            {t('routes.about.timeline')}
          </h2>
          <Timeline items={projection.timeline} label={t('routes.about.timeline')} />
        </section>
      ) : null}

      {projection && projection.values.length > 0 ? (
        <section
          aria-labelledby="about-values-heading"
          className="about-route__section"
          data-testid="about-values"
        >
          <h2 className="type-headline-small" id="about-values-heading">
            {t('routes.about.values')}
          </h2>
          <div className="about-route__value-grid">
            {projection.values.map((value) => (
              <ValueCard
                description={value.description}
                icon={value.icon}
                key={value.id}
                title={value.title}
              />
            ))}
          </div>
        </section>
      ) : null}

      {projection?.cultureTeaser ? (
        <section
          aria-labelledby="about-culture-heading"
          className="about-route__section about-route__culture"
          data-testid="about-culture"
        >
          <h2 className="type-headline-small" id="about-culture-heading">
            {projection.cultureTeaser.title || t('routes.about.culture')}
          </h2>
          {projection.cultureTeaser.bodyHtml ? (
            projection.cultureTeaser.bodyHtml.includes('<') ? (
              <SafeHtml html={projection.cultureTeaser.bodyHtml} />
            ) : (
              <p className="type-body-large">{projection.cultureTeaser.bodyHtml}</p>
            )
          ) : null}
          <Link className="m3-button m3-button--tonal m3-state-layer" to="/careers">
            {projection.cultureTeaser.ctaLabel ?? t('chrome.careers')}
          </Link>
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
