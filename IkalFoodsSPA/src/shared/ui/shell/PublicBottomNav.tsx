import { Icon } from '@shared/ui/Icon/Icon';
import { Link, useRouterState } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

import { getActivePublicDestination } from './public-navigation';

export type PublicBottomNavProps = {
  moreOpen: boolean;
  onMore: () => void;
};

/** Fixed five-item mobile bottom navigation (M-010). */
export function PublicBottomNav({ moreOpen, onMore }: PublicBottomNavProps) {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const { t } = useTranslation();
  const activeDestination = getActivePublicDestination(pathname);
  const current = (destination: typeof activeDestination) =>
    activeDestination === destination ? 'page' : undefined;

  return (
    <nav aria-label={t('shell.primaryNavigation')} className="m3-navigation-bar public-bottom-nav">
      <Link
        aria-current={current('home')}
        className="m3-navigation-destination"
        data-destination="home"
        to="/"
      >
        <Icon decorative name="business" />
        <span>{t('chrome.home')}</span>
      </Link>
      <Link
        aria-current={current('brands')}
        className="m3-navigation-destination"
        data-destination="brands"
        to="/brands"
      >
        <Icon decorative name="storefront" />
        <span>{t('chrome.brands')}</span>
      </Link>
      <Link
        aria-current={current('careers')}
        className="m3-navigation-destination"
        data-destination="careers"
        to="/careers"
      >
        <Icon decorative name="work" />
        <span>{t('chrome.careers')}</span>
      </Link>
      <Link
        aria-current={current('contact')}
        className="m3-navigation-destination"
        data-destination="contact"
        to="/contact"
      >
        <Icon decorative name="contact" />
        <span>{t('chrome.contact')}</span>
      </Link>
      <button
        aria-current={current('more')}
        aria-expanded={moreOpen}
        aria-haspopup="dialog"
        className="m3-navigation-destination"
        data-destination="more"
        onClick={onMore}
        type="button"
      >
        <Icon decorative name="more" />
        <span>{t('chrome.more')}</span>
      </button>
    </nav>
  );
}
