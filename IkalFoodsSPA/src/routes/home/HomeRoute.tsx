import { buildHomeProjection } from '@entities/content/home-projection';
import { CANONICAL_PAGE_SLUGS } from '@entities/content/page-slugs';
import { usePublicPage } from '@entities/content/use-public-page';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { CTASection } from '@shared/ui/content/CTASection';
import { HeroSection } from '@shared/ui/content/HeroSection';
import { PublishedPageRenderer } from '@shared/ui/content/PublishedPageRenderer';
import { SafeHtml } from '@shared/ui/content/SafeHtml';
import { ServiceCard } from '@shared/ui/content/ServiceCard';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { LocalizedContactSocialIcons } from '@shared/ui/social/LocalizedContactSocialIcons';
import { Link } from '@tanstack/react-router';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';

import logoUrl from '../../../Assets/IkalLogo-01.webp?url';

import type { IconName } from '@shared/ui/Icon/icon-registry';

function homeServiceIcon(id: string): IconName {
  if (/digital|online|channel/iu.test(id)) return 'language';
  if (/outlet|hospitality|physical/iu.test(id)) return 'storefront';
  return 'business';
}

/**
 * Company-focused Home route (N-001–N-012).
 * Identity, services, story, careers and contact come from the published Home page projection.
 * The portfolio remains exclusively on the dedicated Brands route.
 */
export function HomeRoute() {
  const { t, i18n } = useTranslation();
  const pageQuery = usePublicPage(CANONICAL_PAGE_SLUGS.home, 'home');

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

      {pageFromCache ? (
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
        >
          <div className="home-route__hero-brandmark">
            <img alt={t('shell.logoAlt')} decoding="async" src={logoUrl} />
          </div>
        </HeroSection>
      ) : null}

      {pageOk && !projection?.hero && pageResult.data.title ? (
        <header className="home-route__title-only">
          <h1 className="type-headline-large" id="home-hero-title">
            {pageResult.data.title}
          </h1>
        </header>
      ) : null}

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
                icon={homeServiceIcon(service.id)}
                key={service.id}
                title={service.title}
              />
            ))}
          </div>
        </section>
      ) : null}

      {/* N-006: trust only from published blocks */}
      {projection?.trust && projection.trust.blocks.length > 0 ? (
        <section
          aria-labelledby="home-trust-heading"
          className="home-route__section home-route__story"
        >
          <div aria-hidden="true" className="home-route__story-mark">
            <img alt="" decoding="async" loading="lazy" src={logoUrl} />
          </div>
          <div className="home-route__story-content">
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
            <Link className="m3-button m3-button--tonal m3-state-layer" to="/about">
              {t('routes.about.title')}
            </Link>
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
          actionGroupContent={
            <LocalizedContactSocialIcons locale={locale} testId="home-contact-social-icons" />
          }
          actionLabel={projection?.contactCta?.actionLabel ?? t('chrome.contact')}
          actionTo="/contact"
          className="home-route__contact contact-social-cta"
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
