import { BidiText } from '@shared/i18n/BidiText';
import { brandPositioningLabel, brandTypeLabel } from '@shared/i18n/brand-enum-labels';
import { Badge } from '@shared/ui/Badge/Badge';
import { Card } from '@shared/ui/Card/Card';
import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';
import { ExternalLink } from '@shared/ui/links/ExternalLink';
import { Link } from '@tanstack/react-router';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';

import type { BrandDestination, BrandListItem } from '@entities/brand/brand-list-model';
import type { PublicBrandResponse } from '@shared/api/generated/types.gen';

export type BrandCardProps = {
  brand: PublicBrandResponse | BrandListItem;
  className?: string;
  /** Optional approved image override from parent. */
  imageSrc?: string | null;
  imageAlt?: string;
  /** Fallback primary action label for brand-detail. */
  actionLabel?: string;
};

function isListItem(brand: PublicBrandResponse | BrandListItem): brand is BrandListItem {
  return 'destinations' in brand && Array.isArray(brand.destinations);
}

function destinationLabel(
  destination: BrandDestination,
  t: (key: string) => string,
  fallbackAction?: string,
): string {
  switch (destination.labelKey) {
    case 'viewBrand':
      return fallbackAction ?? t('routes.brands.viewBrand');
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

function DestinationControl({
  destination,
  fallbackAction,
  name,
}: {
  destination: BrandDestination;
  fallbackAction?: string;
  name: string;
}) {
  const { t } = useTranslation();
  const label = destinationLabel(destination, t, fallbackAction);
  const className = 'm3-button m3-button--tonal m3-state-layer brand-card__action';

  if (destination.disabled || destination.kind === 'unavailable' || !destination.href) {
    return (
      <p
        className="brand-card__unavailable type-label-medium"
        data-destination-kind="unavailable"
        role="status"
      >
        {label}
      </p>
    );
  }

  if (destination.kind === 'brand-detail') {
    const code = destination.href.replace(/^\/brands\//u, '');
    return (
      <Link
        aria-label={`${label}: ${name}`}
        className={className}
        data-destination-kind="brand-detail"
        params={{ brandCode: decodeURIComponent(code) }}
        to="/brands/$brandCode"
      >
        {label}
      </Link>
    );
  }

  return (
    <ExternalLink
      className={className}
      data-destination-kind={destination.kind}
      destinationLabel={`${label}: ${name}`}
      href={destination.href}
    >
      {label}
      {destination.kind === 'app' ? (
        <Icon className="brand-card__action-icon" decorative name="externalLink" />
      ) : null}
    </ExternalLink>
  );
}

/**
 * Backend-driven brand card on elevated surface (M-013 / P-002–P-004).
 * Never hard-codes brand names into branching logic — only renders projection fields.
 */
export function BrandCard({
  actionLabel,
  brand,
  className,
  imageAlt,
  imageSrc: imageSrcProp,
}: BrandCardProps) {
  const { t } = useTranslation();
  const [mediaFailed, setMediaFailed] = useState(false);

  const item: BrandListItem = isListItem(brand)
    ? brand
    : {
        id: brand.brandCode ?? 'brand',
        brandCode: brand.brandCode,
        displayName:
          brand.displayName ?? brand.nameEn ?? brand.nameAr ?? brand.brandCode ?? '',
        description: brand.displayDescription ?? brand.descriptionEn ?? brand.descriptionAr,
        menuCue: brand.brandType
          ? brand.brandType.replaceAll('_', ' ').toLowerCase()
          : undefined,
        positioning: brand.positioning,
        brandType: brand.brandType,
        destinations: brand.brandCode
          ? [
              {
                kind: 'brand-detail' as const,
                labelKey: 'viewBrand' as const,
                href: `/brands/${encodeURIComponent(brand.brandCode)}`,
                disabled: false,
              },
            ]
          : [
              {
                kind: 'unavailable' as const,
                labelKey: 'unavailable' as const,
                disabled: true,
              },
            ],
        source: brand,
      };

  const imageSrc = imageSrcProp ?? item.imageSrc;
  const showImage = Boolean(imageSrc) && !mediaFailed;
  const name = item.displayName;

  return (
    <Card
      className={classNames('brand-card', className)}
      data-brand-code={item.brandCode}
      variant="elevated"
    >
      <div
        className="brand-card__media"
        data-has-image={showImage ? true : undefined}
        data-media-fallback={!showImage ? true : undefined}
      >
        {showImage ? (
          <img
            alt={imageAlt ?? name}
            className="brand-card__image"
            decoding="async"
            loading="lazy"
            onError={() => {
              setMediaFailed(true);
            }}
            src={imageSrc ?? undefined}
          />
        ) : (
          <div aria-hidden="true" className="brand-card__fallback">
            <Icon decorative name="storefront" />
          </div>
        )}
      </div>
      <div className="brand-card__body">
        <h3 className="brand-card__title type-title-medium">
          <BidiText kind="brand">{name}</BidiText>
        </h3>
        {item.menuCue || item.positioning ? (
          <div className="brand-card__meta">
            {item.brandType ? (
              <Badge tone="neutral">{brandTypeLabel(item.brandType, t)}</Badge>
            ) : item.menuCue ? (
              <Badge tone="neutral">{item.menuCue}</Badge>
            ) : null}
            {item.positioning ? (
              <Badge icon={null} tone="information">
                {brandPositioningLabel(item.positioning, t)}
              </Badge>
            ) : null}
          </div>
        ) : null}
        {item.description ? (
          <p className="brand-card__description type-body-medium">{item.description}</p>
        ) : null}
        <div className="brand-card__actions" data-testid="brand-card-destinations">
          {item.destinations.map((destination) => (
            <DestinationControl
              destination={destination}
              fallbackAction={actionLabel}
              key={`${destination.kind}-${destination.href ?? destination.labelKey}`}
              name={name}
            />
          ))}
        </div>
      </div>
    </Card>
  );
}
