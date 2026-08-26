import { buildContactProjection } from '@entities/content/contact-projection';
import { CANONICAL_PAGE_SLUGS } from '@entities/content/page-slugs';
import { usePublicPage } from '@entities/content/use-public-page';
import { ContactForm } from '@features/contact-form/ContactForm';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { HeroSection } from '@shared/ui/content/HeroSection';
import { PublishedPageRenderer } from '@shared/ui/content/PublishedPageRenderer';
import { SafeHtml } from '@shared/ui/content/SafeHtml';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { Icon } from '@shared/ui/Icon/Icon';
import { ExternalLink } from '@shared/ui/links/ExternalLink';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { LocalizedContactSocialIcons } from '@shared/ui/social/LocalizedContactSocialIcons';
import { Link } from '@tanstack/react-router';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';

import type { ContactChannel } from '@entities/content/contact-projection';
import type { IconName } from '@shared/ui/Icon/icon-registry';

function channelIcon(kind: ContactChannel['kind']): IconName {
  switch (kind) {
    case 'phone':
      return 'contact';
    case 'email':
      return 'article';
    case 'map':
      return 'location';
    case 'social':
      return 'share';
    default:
      return 'contact';
  }
}

function ContactChannelAction({ channel }: { channel: ContactChannel }) {
  const { t } = useTranslation();
  const kindLabel = t(`routes.contact.channel.${channel.kind}`);
  const accessibleName = `${kindLabel}: ${channel.label}`;

  if (channel.href.startsWith('tel:') || channel.href.startsWith('mailto:')) {
    return (
      <a
        className="m3-button m3-button--tonal m3-state-layer contact-route__channel"
        data-channel-kind={channel.kind}
        href={channel.href}
      >
        <Icon decorative name={channelIcon(channel.kind)} />
        <span>{channel.label}</span>
        <span className="visually-hidden">{accessibleName}</span>
      </a>
    );
  }

  if (channel.href.startsWith('/')) {
    return (
      <a
        className="m3-button m3-button--tonal m3-state-layer contact-route__channel"
        data-channel-kind={channel.kind}
        href={channel.href}
      >
        <Icon decorative name={channelIcon(channel.kind)} />
        <span>{channel.label}</span>
      </a>
    );
  }

  return (
    <ExternalLink
      className="m3-button m3-button--tonal m3-state-layer contact-route__channel"
      data-channel-kind={channel.kind}
      destinationLabel={accessibleName}
      href={channel.href}
    >
      <Icon decorative name={channelIcon(channel.kind)} />
      <span>{channel.label}</span>
    </ExternalLink>
  );
}

/**
 * Contact route: published page + destinations + schema-aligned form (R-001–R-006).
 */
export function ContactRoute() {
  const { t, i18n } = useTranslation();
  const pageQuery = usePublicPage(CANONICAL_PAGE_SLUGS.contact, 'contact');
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
  const projection = pageOk ? buildContactProjection(pageResult.data) : null;

  const documentTitle = useMemo(() => {
    const pageTitle = pageMissing
      ? t('routes.unavailable.title')
      : pageOk && pageResult.data.title
        ? pageResult.data.title
        : t('routes.contact.title');
    return `${pageTitle} · ${t('foundation.title')}`;
  }, [pageMissing, pageOk, pageResult, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: projection?.hero?.proposition ?? t('routes.contact.title'),
    noIndex: Boolean(pageMissing),
  });

  return (
    <PageContainer
      className="contact-route"
      data-locale={i18n.language}
      data-route="contact"
      lang={i18n.language}
    >
      {pageLoading ? (
        <section
          aria-busy="true"
          aria-label={t('network.loading')}
          className="contact-route__section"
        >
          <Skeleton height="10rem" variant="rectangular" />
        </section>
      ) : null}

      {pageFromCache ? (
        <p className="contact-route__stale type-label-large" data-state="stale" role="status">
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
          proposition={projection.hero.proposition}
          title={projection.hero.title}
          titleId="contact-hero-title"
        />
      ) : null}

      {pageOk && !projection?.hero ? (
        <header className="contact-route__title-only">
          <h1 className="type-headline-large" id="contact-hero-title">
            {pageResult.data.title ?? t('routes.contact.title')}
          </h1>
        </header>
      ) : null}

      {projection?.introHtml ? (
        <section className="contact-route__section" data-testid="contact-intro">
          {projection.introHtml.includes('<') ? (
            <SafeHtml html={projection.introHtml} />
          ) : (
            <p className="type-body-large">{projection.introHtml}</p>
          )}
        </section>
      ) : null}

      {/* R-002: only backend-supplied channels */}
      {projection && projection.channels.length > 0 ? (
        <section
          aria-labelledby="contact-channels-heading"
          className="contact-route__section"
          data-testid="contact-channels"
        >
          <h2 className="type-headline-small" id="contact-channels-heading">
            {t('routes.contact.channelsTitle')}
          </h2>
          <div className="contact-route__channel-grid">
            {projection.channels.map((channel) => (
              <ContactChannelAction channel={channel} key={channel.id} />
            ))}
          </div>
        </section>
      ) : null}

      {pageOk ? (
        <section
          aria-labelledby="contact-social-heading"
          className="contact-route__section contact-route__social contact-social-cta contact-social-cta--links-only"
          data-testid="contact-social-links"
        >
          <h2 className="type-headline-small" id="contact-social-heading">
            {t('routes.contact.socialTitle')}
          </h2>
          <div className="cta-section__actions">
            <LocalizedContactSocialIcons
              locale={i18n.language}
              testId="contact-page-social-icons"
            />
          </div>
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

      {/* Form remains available even if page content is missing — public write surface */}
      {!pageLoading ? (
        <section
          aria-labelledby="contact-form-heading"
          className="contact-route__section contact-route__form-section"
        >
          <ContactForm />
        </section>
      ) : null}
    </PageContainer>
  );
}
