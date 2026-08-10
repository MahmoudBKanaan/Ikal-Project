import { LanguageSwitch } from '@shared/i18n/LanguageSwitch';
import { Icon } from '@shared/ui/Icon/Icon';
import { Link } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

import logoUrl from '../../../../Logo.svg?url';

export type PublicHeaderProps = {
  moreOpen: boolean;
  onMore: () => void;
};

/** Compact sticky public header: mark, language, More (M-010). */
export function PublicHeader({ moreOpen, onMore }: PublicHeaderProps) {
  const { t } = useTranslation();
  return (
    <header className="public-header m3-surface" data-surface="navigation">
      <Link aria-label={t('shell.homeLabel')} className="public-header__brand" to="/">
        <img alt={t('shell.logoAlt')} height="54" src={logoUrl} width="78" />
      </Link>
      <div className="public-header__actions">
        <LanguageSwitch />
        <button
          aria-expanded={moreOpen}
          aria-haspopup="dialog"
          aria-label={t('shell.moreLabel')}
          className="public-header__more m3-button m3-button--text m3-state-layer"
          onClick={onMore}
          type="button"
        >
          <Icon decorative name="more" />
          <span>{t('chrome.more')}</span>
        </button>
      </div>
    </header>
  );
}
