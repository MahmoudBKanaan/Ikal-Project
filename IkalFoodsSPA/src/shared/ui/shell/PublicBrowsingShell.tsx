import { CookieConsentBanner } from '@features/cookie-consent/CookieConsentBanner';
import { runtimeConfig } from '@shared/config/runtime-config';
import { Outlet } from '@tanstack/react-router';
import { useState } from 'react';

import { MoreSheet } from './MoreSheet';
import { PublicBottomNav } from './PublicBottomNav';
import { PublicFooter } from './PublicFooter';
import { PublicHeader } from './PublicHeader';
import { RouteFocusManager } from './RouteFocusManager';

export function PublicBrowsingShell() {
  const [moreOpen, setMoreOpen] = useState(false);

  return (
    <div className="public-shell" data-shell="public">
      <RouteFocusManager />
      <PublicHeader
        moreOpen={moreOpen}
        onMore={() => {
          setMoreOpen(true);
        }}
      />
      <div className="public-shell__route">
        <Outlet />
      </div>
      {/* T-007: consent UI absent when analytics/consent mode is disabled. */}
      {runtimeConfig.cookieConsentEnabled ? <CookieConsentBanner /> : null}
      <PublicFooter />
      <PublicBottomNav
        moreOpen={moreOpen}
        onMore={() => {
          setMoreOpen(true);
        }}
      />
      <MoreSheet
        onClose={() => {
          setMoreOpen(false);
        }}
        open={moreOpen}
      />
    </div>
  );
}
