import { classNames } from '@shared/ui/class-names';
import { Link } from '@tanstack/react-router';
import { useState } from 'react';

import type { ReactNode } from 'react';

export type HeroCta = Readonly<{
  label: string;
  to: string;
  variant?: 'filled' | 'tonal' | 'elevated' | 'text';
}>;

export type HeroSectionProps = {
  className?: string;
  /** Primary headline — route may already own h1; use headingLevel accordingly. */
  title: string;
  titleId?: string;
  proposition?: string;
  /** Media URL from approved backend projection only. */
  mediaSrc?: string | null;
  mediaAlt?: string;
  primaryCta?: HeroCta;
  secondaryCta?: HeroCta;
  headingLevel?: 1 | 2;
  children?: ReactNode;
};

/**
 * Contrast-safe hero: scrim over media so text remains readable (M-012).
 * Broken media falls back to tonal surface without inventing imagery (N-010).
 */
export function HeroSection({
  children,
  className,
  headingLevel = 1,
  mediaAlt = '',
  mediaSrc,
  primaryCta,
  proposition,
  secondaryCta,
  title,
  titleId,
}: HeroSectionProps) {
  const HeadingTag = headingLevel === 1 ? 'h1' : 'h2';
  const [mediaFailed, setMediaFailed] = useState(false);
  const hasMedia = Boolean(mediaSrc) && !mediaFailed;

  return (
    <section
      aria-labelledby={titleId}
      className={classNames('content-hero', hasMedia && 'content-hero--with-media', className)}
      data-has-media={hasMedia ? true : undefined}
      data-media-fallback={mediaFailed ? true : undefined}
    >
      {hasMedia ? (
        <div className="content-hero__media">
          <img
            alt={mediaAlt}
            className="content-hero__image"
            decoding="async"
            loading="eager"
            onError={() => {
              setMediaFailed(true);
            }}
            src={mediaSrc ?? undefined}
          />
          <div aria-hidden="true" className="content-hero__scrim" />
        </div>
      ) : null}

      <div className="content-hero__body">
        <HeadingTag className="content-hero__title type-headline-large" id={titleId}>
          {title}
        </HeadingTag>
        {proposition ? (
          <p className="content-hero__proposition type-body-large">{proposition}</p>
        ) : null}
        {primaryCta || secondaryCta ? (
          <div className="content-hero__actions">
            {primaryCta ? (
              <Link
                className={`m3-button m3-button--${primaryCta.variant ?? 'filled'} m3-state-layer`}
                to={primaryCta.to}
              >
                {primaryCta.label}
              </Link>
            ) : null}
            {secondaryCta ? (
              <Link
                className={`m3-button m3-button--${secondaryCta.variant ?? 'tonal'} m3-state-layer`}
                to={secondaryCta.to}
              >
                {secondaryCta.label}
              </Link>
            ) : null}
          </div>
        ) : null}
        {children}
      </div>
    </section>
  );
}
