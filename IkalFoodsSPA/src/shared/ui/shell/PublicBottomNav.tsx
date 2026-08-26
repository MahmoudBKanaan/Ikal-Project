import { runtimeConfig } from '@shared/config/runtime-config';
import { Icon } from '@shared/ui/Icon/Icon';
import { Link, useRouterState } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

import { getActivePublicDestination } from './public-navigation';

export type PublicBottomNavProps = {
  onNavigate?: () => void;
};

/** Direct public navigation embedded in the unified header. */
export function PublicBottomNav({ onNavigate }: PublicBottomNavProps) {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const { t } = useTranslation();
  const activeDestination = getActivePublicDestination(pathname);
  const current = (destination: NonNullable<typeof activeDestination>) =>
    activeDestination === destination ? 'page' : undefined;

  return (
    <nav aria-label={t('shell.primaryNavigation')} className="public-bottom-nav">
      <Link
        aria-current={current('home')}
        className="m3-navigation-destination"
        data-destination="home"
        onClick={onNavigate}
        to="/"
      >
        <Icon decorative name="business" />
        <span>{t('chrome.home')}</span>
      </Link>
      <Link
        aria-current={current('brands')}
        className="m3-navigation-destination"
        data-destination="brands"
        onClick={onNavigate}
        to="/brands"
      >
        <Icon decorative name="storefront" />
        <span>{t('chrome.brands')}</span>
      </Link>
      <Link
        aria-current={current('services')}
        className="m3-navigation-destination"
        data-destination="services"
        onClick={onNavigate}
        to="/services"
      >
        <Icon decorative name="article" />
        <span>{t('chrome.services')}</span>
      </Link>
      <Link
        aria-current={current('careers')}
        className="m3-navigation-destination"
        data-destination="careers"
        onClick={onNavigate}
        to="/careers"
      >
        <Icon decorative name="work" />
        <span>{t('chrome.careers')}</span>
      </Link>
      <Link
        aria-current={current('contact')}
        className="m3-navigation-destination"
        data-destination="contact"
        onClick={onNavigate}
        to="/contact"
      >
        <Icon decorative name="contact" />
        <span>{t('chrome.contact')}</span>
      </Link>
      <Link
        aria-current={current('about')}
        className="m3-navigation-destination"
        data-destination="about"
        onClick={onNavigate}
        to="/about"
      >
        <Icon decorative name="business" />
        <span>{t('chrome.about')}</span>
      </Link>
      <Link
        aria-current={current('faq')}
        className="m3-navigation-destination"
        data-destination="faq"
        onClick={onNavigate}
        to="/faq"
      >
        <Icon decorative name="contact" />
        <span>{t('chrome.faq')}</span>
      </Link>
      {runtimeConfig.cookieConsentEnabled ? (
        <Link
          aria-current={current('cookies')}
          className="m3-navigation-destination"
          data-destination="cookies"
          onClick={onNavigate}
          to="/cookies"
        >
          <Icon decorative name="policy" />
          <span>{t('routes.cookies.title')}</span>
        </Link>
      ) : null}
    </nav>
  );
}
