import { runtimeConfig } from '@shared/config/runtime-config';
import { BottomSheet } from '@shared/ui/BottomSheet/BottomSheet';
import { Icon } from '@shared/ui/Icon/Icon';
import { Link, useRouterState } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

export type MoreSheetProps = {
  onClose: () => void;
  open: boolean;
};

/** More destinations: About, Services, FAQ, legal, conditional cookies (M-010). */
export function MoreSheet({ onClose, open }: MoreSheetProps) {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const { t } = useTranslation();

  const current = (path: string) => (pathname === path ? 'page' : undefined);

  return (
    <BottomSheet
      closeLabel={t('accessibility.close')}
      onClose={onClose}
      open={open}
      purpose="more-navigation"
      title={t('shell.moreNavigation')}
    >
      <nav aria-label={t('shell.moreNavigation')} className="more-sheet__navigation">
        <Link aria-current={current('/about')} onClick={onClose} to="/about">
          <Icon decorative name="business" />
          <span>{t('chrome.about')}</span>
        </Link>
        <Link aria-current={current('/services')} onClick={onClose} to="/services">
          <Icon decorative name="article" />
          <span>{t('chrome.services')}</span>
        </Link>
        <Link aria-current={current('/faq')} onClick={onClose} to="/faq">
          <Icon decorative name="contact" />
          <span>{t('chrome.faq')}</span>
        </Link>
        <Link aria-current={current('/privacy')} onClick={onClose} to="/privacy">
          <Icon decorative name="policy" />
          <span>{t('routes.privacy.title')}</span>
        </Link>
        <Link aria-current={current('/terms')} onClick={onClose} to="/terms">
          <Icon decorative name="article" />
          <span>{t('routes.terms.title')}</span>
        </Link>
        {runtimeConfig.cookieConsentEnabled ? (
          <Link aria-current={current('/cookies')} onClick={onClose} to="/cookies">
            <Icon decorative name="policy" />
            <span>{t('routes.cookies.title')}</span>
          </Link>
        ) : null}
      </nav>
    </BottomSheet>
  );
}
