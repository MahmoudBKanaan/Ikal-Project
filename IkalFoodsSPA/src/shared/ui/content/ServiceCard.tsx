import { Card } from '@shared/ui/Card/Card';
import { classNames } from '@shared/ui/class-names';
import { Icon } from '@shared/ui/Icon/Icon';
import { ExternalLink } from '@shared/ui/links/ExternalLink';
import { Link } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

import type { IconName } from '@shared/ui/Icon/icon-registry';
import type { ReactNode } from 'react';

export type ServiceCardProps = {
  title: string;
  description?: string;
  /** Availability qualifier from published content only. */
  qualifier?: string;
  icon?: IconName;
  ctaLabel?: string;
  /** Internal SPA path. */
  ctaTo?: string;
  /** Safe external URL (O-011). */
  externalHref?: string;
  /** CTA present but destination missing/unsafe (O-011). */
  destinationUnavailable?: boolean;
  className?: string;
  children?: ReactNode;
  /** O-008: careers / contact business actions. */
  businessAction?: 'careers' | 'contact';
};

/**
 * Published service/channel card (M-013). Does not invent availability.
 * External destinations use safe ExternalLink; unavailable destinations show chrome fallbacks (O-011).
 */
export function ServiceCard({
  businessAction,
  children,
  className,
  ctaLabel,
  ctaTo,
  description,
  destinationUnavailable = false,
  externalHref,
  icon = 'article',
  qualifier,
  title,
}: ServiceCardProps) {
  const { t } = useTranslation();

  return (
    <Card
      className={classNames('service-card', className)}
      data-business-action={businessAction}
      data-service-icon={icon}
      data-destination={
        destinationUnavailable
          ? 'unavailable'
          : externalHref
            ? 'external'
            : ctaTo
              ? 'internal'
              : undefined
      }
      variant="elevated"
    >
      <div className="service-card__header">
        <div className="service-card__icon" aria-hidden="true">
          <Icon decorative name={icon} />
        </div>
        <h3 className="service-card__title type-title-medium">{title}</h3>
      </div>
      <div className="service-card__body">
        {description ? (
          <p className="service-card__description type-body-medium">{description}</p>
        ) : null}
        {qualifier ? (
          <p className="service-card__qualifier type-label-medium">{qualifier}</p>
        ) : null}
        {children}
        {ctaLabel && ctaTo && !destinationUnavailable && !externalHref ? (
          <Link className="m3-button m3-button--text m3-state-layer service-card__cta" to={ctaTo}>
            {ctaLabel}
          </Link>
        ) : null}
        {ctaLabel && externalHref && !destinationUnavailable ? (
          <ExternalLink
            className="m3-button m3-button--text m3-state-layer service-card__cta"
            destinationLabel={ctaLabel}
            href={externalHref}
          >
            {ctaLabel}
          </ExternalLink>
        ) : null}
        {destinationUnavailable ? (
          <div className="service-card__unavailable" data-testid="service-destination-unavailable">
            <p className="type-body-medium">{t('network.externalUnavailable')}</p>
            <div className="service-card__unavailable-actions">
              <Link className="m3-button m3-button--text m3-state-layer" to="/brands">
                {t('chrome.brands')}
              </Link>
              <Link className="m3-button m3-button--text m3-state-layer" to="/contact">
                {t('chrome.contact')}
              </Link>
            </div>
          </div>
        ) : null}
      </div>
    </Card>
  );
}
