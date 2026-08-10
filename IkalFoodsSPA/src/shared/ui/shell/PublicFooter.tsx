import { runtimeConfig } from '@shared/config/runtime-config';
import { Link } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

/** Legal/help footer links without private company data (M-010). */
export function PublicFooter() {
  const { t } = useTranslation();
  return (
    <footer className="public-footer m3-surface" data-surface="card" id="more-navigation">
      <nav aria-label={t('shell.moreNavigation')}>
        <Link to="/about">{t('chrome.about')}</Link>
        <Link to="/services">{t('chrome.services')}</Link>
        <Link to="/faq">{t('chrome.faq')}</Link>
        <Link to="/privacy">{t('routes.privacy.title')}</Link>
        <Link to="/terms">{t('routes.terms.title')}</Link>
        {runtimeConfig.cookieConsentEnabled ? (
          <Link to="/cookies">{t('routes.cookies.title')}</Link>
        ) : null}
      </nav>
    </footer>
  );
}
