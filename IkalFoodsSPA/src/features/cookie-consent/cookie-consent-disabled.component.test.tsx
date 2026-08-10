import { render, screen } from '@testing-library/react';

import { ConsentProvider } from './ConsentContext';
import { CookieConsentBanner } from './CookieConsentBanner';
import { resetLocalAnalyticsForTests, isLocalAnalyticsLoaded } from './local-analytics';

vi.mock('@shared/config/runtime-config', () => ({
  runtimeConfig: {
    apiBaseUrl: '',
    apiDiagnosticsEnabled: false,
    appEnvironment: 'test',
    captchaSiteKey: undefined,
    cookieConsentEnabled: false,
    isDevelopment: true,
    publicAssetOrigin: undefined,
  },
}));

describe('Cookie consent disabled (T-007)', () => {
  beforeEach(() => {
    resetLocalAnalyticsForTests();
  });

  it('does not render banner and does not load analytics', () => {
    render(
      <ConsentProvider>
        <CookieConsentBanner />
      </ConsentProvider>,
    );
    expect(screen.queryByTestId('cookie-consent-banner')).not.toBeInTheDocument();
    expect(isLocalAnalyticsLoaded()).toBe(false);
  });
});
