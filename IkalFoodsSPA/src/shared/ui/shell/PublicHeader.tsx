import { LanguageSwitch } from '@shared/i18n/LanguageSwitch';
import { Icon } from '@shared/ui/Icon/Icon';
import { Link } from '@tanstack/react-router';
import { useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';

import { PublicBottomNav } from './PublicBottomNav';
import logoUrl from '../../../../Assets/IkalLogo-01.webp?url';

export type PublicHeaderProps = Record<string, never>;

const COMPACT_HEADER_QUERY = '(max-width: 80rem)';

function compactHeaderMatches(): boolean {
  return (
    typeof window !== 'undefined' &&
    typeof window.matchMedia === 'function' &&
    window.matchMedia(COMPACT_HEADER_QUERY).matches
  );
}

function useCompactHeader(): boolean {
  const [compact, setCompact] = useState(compactHeaderMatches);

  useEffect(() => {
    if (typeof window.matchMedia !== 'function') return;
    const media = window.matchMedia(COMPACT_HEADER_QUERY);
    const update = () => {
      setCompact(media.matches);
    };
    media.addEventListener('change', update);
    return () => {
      media.removeEventListener('change', update);
    };
  }, []);

  return compact;
}

function CompactPublicNavigation() {
  const { t } = useTranslation();
  const [menuOpen, setMenuOpen] = useState(false);
  const dialogRef = useRef<HTMLDialogElement>(null);
  const menuButtonRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;

    if (menuOpen && !dialog.open) {
      dialog.showModal();
      const previousOverflow = document.body.style.overflow;
      document.body.style.overflow = 'hidden';
      return () => {
        document.body.style.overflow = previousOverflow;
        if (dialog.open) dialog.close();
      };
    }

    if (!menuOpen && dialog.open) {
      dialog.close();
      menuButtonRef.current?.focus();
    }
  }, [menuOpen]);

  const closeMenu = () => {
    setMenuOpen(false);
  };

  return (
    <>
      <button
        aria-controls="public-mobile-navigation"
        aria-expanded={menuOpen}
        aria-label={t('shell.openNavigation')}
        className="public-header__menu-button m3-button--tonal"
        onClick={() => {
          setMenuOpen(true);
        }}
        ref={menuButtonRef}
        type="button"
      >
        <Icon decorative name="menu" />
      </button>
      <dialog
        aria-label={t('shell.mobileNavigation')}
        className="public-menu-dialog"
        id="public-mobile-navigation"
        onCancel={(event) => {
          event.preventDefault();
          closeMenu();
        }}
        onClose={() => {
          setMenuOpen(false);
          menuButtonRef.current?.focus();
        }}
        ref={dialogRef}
      >
        <div className="public-menu-dialog__topbar">
          <Link
            aria-label={t('shell.homeLabel')}
            className="public-menu-dialog__brand"
            onClick={closeMenu}
            to="/"
          >
            <img alt={t('shell.logoAlt')} height="80" src={logoUrl} width="80" />
          </Link>
          <button
            aria-label={t('shell.closeNavigation')}
            className="public-menu-dialog__close m3-button--tonal"
            onClick={closeMenu}
            type="button"
          >
            <Icon decorative name="close" />
          </button>
        </div>
        <PublicBottomNav onNavigate={closeMenu} />
        <div className="public-menu-dialog__footer">
          <LanguageSwitch />
        </div>
      </dialog>
    </>
  );
}

/** Unified public header: brand, direct category navigation, and language switcher. */
export function PublicHeader() {
  const { t } = useTranslation();
  const compact = useCompactHeader();

  return (
    <header className="public-header m3-surface" data-surface="navigation">
      <Link aria-label={t('shell.homeLabel')} className="public-header__brand" to="/">
        <img alt={t('shell.logoAlt')} height="80" src={logoUrl} width="80" />
      </Link>
      {compact ? (
        <CompactPublicNavigation />
      ) : (
        <>
          <PublicBottomNav />
          <div className="public-header__actions">
            <LanguageSwitch />
          </div>
        </>
      )}
    </header>
  );
}
