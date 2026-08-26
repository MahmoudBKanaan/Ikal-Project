import { CookieConsentBanner } from '@features/cookie-consent/CookieConsentBanner';
import { runtimeConfig } from '@shared/config/runtime-config';
import { Outlet } from '@tanstack/react-router';

import { PublicHeader } from './PublicHeader';
import { RouteFocusManager } from './RouteFocusManager';

export function PublicBrowsingShell() {
  return (
    <div className="public-shell" data-shell="public">
      <RouteFocusManager />
      <PublicHeader />
      <div className="public-shell__route">
        <Outlet />
      </div>
      {/* T-007: consent UI absent when analytics/consent mode is disabled. */}
      {runtimeConfig.cookieConsentEnabled ? <CookieConsentBanner /> : null}
    </div>
  );
}
