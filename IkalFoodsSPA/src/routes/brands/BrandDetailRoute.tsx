import { buildBrandDetailProjection } from '@entities/brand/brand-detail-model';
import { usePublicBrand } from '@entities/brand/use-public-brand';
import { usePublicBrandMenu } from '@entities/brand/use-public-brand-menu';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { brandPositioningLabel, brandTypeLabel } from '@shared/i18n/brand-enum-labels';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { Badge } from '@shared/ui/Badge/Badge';
import { CTASection } from '@shared/ui/content/CTASection';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { ExternalLink } from '@shared/ui/links/ExternalLink';
import { SafeBackLink } from '@shared/ui/links/SafeBackLink';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { LocalizedContactSocialIcons } from '@shared/ui/social/LocalizedContactSocialIcons';
import { getRouteApi, Link } from '@tanstack/react-router';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';

import type { BrandDestination } from '@entities/brand/brand-list-model';

const brandDetailRouteApi = getRouteApi('/brands/$brandCode');

function destinationLabel(destination: BrandDestination, t: (key: string) => string): string {
  switch (destination.labelKey) {
    case 'viewWebsite':
      return t('routes.brands.viewWebsite');
    case 'openApp':
      return t('routes.brands.openApp');
    case 'findBranch':
      return t('routes.brands.findBranch');
    case 'unavailable':
      return t('routes.brands.destinationUnavailable');
    default:
      return t('routes.brands.viewBrand');
  }
}

/**
 * Brand Detail: getBrand + optional menu preview (P-009–P-013).
 * Omits location/hours; never derives prices, open status, offers, or ordering.
 */
export function BrandDetailRoute() {
  const { t, i18n } = useTranslation();
  const { brandCode: rawCode } = brandDetailRouteApi.useParams();
  const brandCode = rawCode.trim();

  const brandQuery = usePublicBrand(brandCode);
  const brandResult = brandQuery.data;
  const brandLoading = brandQuery.isLoading || brandQuery.isPending;

  const brandOk = brandResult?.ok === true;
  const brandMissing =
    !brandLoading &&
    brandResult &&
    !brandResult.ok &&
    isGenericUnavailableFailure(brandResult.failureKind);
  const brandTransportError =
    !brandLoading &&
    brandResult &&
    !brandResult.ok &&
    !isGenericUnavailableFailure(brandResult.failureKind);

  // Menu only when brand identity loads successfully
  const menuQuery = usePublicBrandMenu(brandCode, brandOk);
  const menuResult = menuQuery.data;
  const menuLoading = brandOk && (menuQuery.isLoading || menuQuery.isPending);
  const menuOk = menuResult?.ok === true;
  const menuFromCache = isServedFromCache(menuResult);
  const brandFromCache = isServedFromCache(brandResult);

  const projection = useMemo(() => {
    if (!brandOk) return null;
    const menuCatalog = menuOk ? menuResult.data : null;
    return buildBrandDetailProjection(brandResult.data, menuCatalog);
  }, [brandOk, brandResult, menuOk, menuResult]);

  const publicDestinations = useMemo(
    () =>
      (projection?.destinations ?? []).filter((destination) => destination.kind !== 'brand-detail'),
    [projection?.destinations],
  );

  const brandImageSrc = projection?.imageSrc;

  const documentTitle = useMemo(() => {
    if (brandMissing || !projection) {
      return `${t('routes.unavailable.title')} · ${t('foundation.title')}`;
    }
    return `${projection.displayName} · ${t('foundation.title')}`;
  }, [brandMissing, projection, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: projection?.story ?? t('routes.brandDetail.title'),
    noIndex: brandMissing === true || !projection,
  });

  return (
    <PageContainer
      className="brand-detail-route"
      data-locale={i18n.language}
      data-route="brand-detail"
      lang={i18n.language}
    >
      <div className="brand-detail-route__back">
        <SafeBackLink fallback="/brands" label={t('shell.backToBrands')} />
      </div>

      {brandLoading ? (
        <section
          aria-busy="true"
          aria-label={t('network.loading')}
          className="brand-detail-route__section"
          data-testid="brand-detail-loading"
        >
          <Skeleton height="8rem" variant="rectangular" />
          <Skeleton height="4rem" variant="rectangular" />
        </section>
      ) : null}

      {brandFromCache || menuFromCache ? (
        <p className="brand-detail-route__stale type-label-large" data-state="stale" role="status">
          {t('network.stale')}
        </p>
      ) : null}

      {/* P-013: generic unavailable for missing/inactive/unpublished */}
      {brandMissing || (brandOk && !projection) ? (
        <div data-testid="brand-detail-unavailable">
          <StatePanel
            description={t('routes.unavailable.description')}
            title={t('routes.unavailable.title')}
            variant="unavailable"
          >
            <Link className="m3-button m3-button--tonal m3-state-layer" to="/brands">
              {t('shell.backToBrands')}
            </Link>
          </StatePanel>
        </div>
      ) : null}

      {brandTransportError ? (
        <StatePanel
          description={t('network.error')}
          onRetry={() => {
            void brandQuery.refetch();
          }}
          title={t('network.unavailable')}
          variant={brandResult.failureKind === 'network-offline' ? 'offline' : 'error'}
        />
      ) : null}

      {projection ? (
        <>
          <header className="brand-detail-route__hero" data-testid="brand-detail-identity">
            {brandImageSrc ? (
              <div className="brand-detail-route__media">
                <img
                  alt={projection.displayName}
                  className="brand-detail-route__image"
                  decoding="async"
                  src={brandImageSrc}
                />
              </div>
            ) : null}
            <div className="brand-detail-route__identity">
              <h1 className="type-headline-large" id="brand-detail-title">
                {projection.displayName}
              </h1>
              {projection.menuCue || projection.positioning ? (
                <div className="brand-detail-route__meta">
                  {projection.brandType ? (
                    <Badge tone="neutral">{brandTypeLabel(projection.brandType, t)}</Badge>
                  ) : projection.menuCue ? (
                    <Badge tone="neutral">{projection.menuCue}</Badge>
                  ) : null}
                  {projection.positioning ? (
                    <Badge icon={null} tone="information">
                      {brandPositioningLabel(projection.positioning, t)}
                    </Badge>
                  ) : null}
                </div>
              ) : null}
              <p className="type-label-medium brand-detail-route__code">
                {t('routes.brandDetail.codeLabel')}: {projection.brandCode}
              </p>
            </div>
          </header>

          {/* P-010: story from backend description fields only */}
          {projection.story ? (
            <section
              aria-labelledby="brand-detail-story-heading"
              className="brand-detail-route__section"
              data-testid="brand-detail-story"
            >
              <h2 className="type-headline-small" id="brand-detail-story-heading">
                {t('routes.brandDetail.story')}
              </h2>
              <p className="type-body-large">{projection.story}</p>
            </section>
          ) : null}

          {/* P-010/P-004: public destinations (not self brand-detail link) */}
          {publicDestinations.length > 0 ? (
            <section
              aria-labelledby="brand-detail-destinations-heading"
              className="brand-detail-route__section"
              data-testid="brand-detail-destinations"
            >
              <h2 className="type-headline-small" id="brand-detail-destinations-heading">
                {t('routes.brandDetail.destinations')}
              </h2>
              <div className="brand-detail-route__destination-list">
                {publicDestinations.map((destination) => {
                  const label = destinationLabel(destination, t);
                  if (destination.disabled || !destination.href) {
                    return (
                      <p
                        className="type-label-medium"
                        data-destination-kind="unavailable"
                        key={`${destination.kind}-unavailable`}
                        role="status"
                      >
                        {label}
                      </p>
                    );
                  }
                  return (
                    <ExternalLink
                      className="m3-button m3-button--tonal m3-state-layer"
                      data-destination-kind={destination.kind}
                      destinationLabel={`${label}: ${projection.displayName}`}
                      href={destination.href}
                      key={`${destination.kind}-${destination.href}`}
                    >
                      {label}
                    </ExternalLink>
                  );
                })}
              </div>
            </section>
          ) : null}

          {/* P-011: location/hours intentionally omitted — no contract */}
          <div aria-hidden="true" data-location-hours="omitted" hidden />
          {/* P-012 markers */}
          <div
            aria-hidden="true"
            data-commercial-signals="absent"
            data-open-status="absent"
            hidden
          />

          {/* P-010: menu preview without prices/ordering */}
          <section
            aria-labelledby="brand-detail-menu-heading"
            className="brand-detail-route__section"
            data-testid="brand-detail-menu"
          >
            <h2 className="type-headline-small" id="brand-detail-menu-heading">
              {t('routes.brandDetail.menuPreview')}
            </h2>
            {menuLoading ? (
              <div aria-busy="true" aria-label={t('network.loading')}>
                <Skeleton height="6rem" variant="rectangular" />
              </div>
            ) : null}
            {!menuLoading && menuResult && !menuResult.ok ? (
              <StatePanel
                description={t('network.error')}
                onRetry={() => {
                  void menuQuery.refetch();
                }}
                title={t('network.unavailable')}
                variant={menuResult.failureKind === 'network-offline' ? 'offline' : 'error'}
              />
            ) : null}
            {!menuLoading && menuOk && projection.menuPreview.length === 0 ? (
              <p className="type-body-medium" data-testid="brand-detail-menu-empty">
                {t('routes.brandDetail.menuEmpty')}
              </p>
            ) : null}
            {projection.menuPreviewSections.length > 0 ? (
              <div className="brand-detail-route__menu-sections">
                {projection.menuPreviewSections.map((section) => (
                  <section
                    aria-labelledby={section.label ? `${section.id}-heading` : undefined}
                    className="brand-detail-route__menu-section"
                    key={section.id}
                  >
                    {section.label ? (
                      <h3
                        className="brand-detail-route__menu-category type-title-large"
                        id={`${section.id}-heading`}
                      >
                        {section.label}
                      </h3>
                    ) : null}
                    <ul className="brand-detail-route__menu-list">
                      {section.items.map((item) => (
                        <li className="brand-detail-route__menu-item m3-surface" key={item.id}>
                          {item.imageSrc ? (
                            <img
                              alt=""
                              className="brand-detail-route__menu-item-image"
                              decoding="async"
                              loading="lazy"
                              src={item.imageSrc}
                            />
                          ) : null}
                          <h4 className="type-title-small">{item.name}</h4>
                          {item.description ? (
                            <p className="type-body-medium">{item.description}</p>
                          ) : null}
                        </li>
                      ))}
                    </ul>
                  </section>
                ))}
              </div>
            ) : null}
          </section>

          <CTASection
            actionGroupContent={
              <LocalizedContactSocialIcons
                destinations={projection.socialDestinations}
                locale={i18n.language}
                testId="brand-contact-social-icons"
              />
            }
            actionLabel={t('chrome.contact')}
            actionTo="/contact"
            className="brand-detail-route__contact contact-social-cta"
            description={t('routes.brandDetail.contactDescription')}
            title={t('routes.brandDetail.contactTitle')}
            variant="tonal"
          />
        </>
      ) : null}
    </PageContainer>
  );
}
