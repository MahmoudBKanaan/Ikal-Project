import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import { clearConsentChoicesForTests } from './consent-storage';
import { ConsentProvider } from './ConsentContext';
import { CookieConsentBanner } from './CookieConsentBanner';
import {
  isLocalAnalyticsLoaded,
  resetLocalAnalyticsForTests,
} from './local-analytics';

import type { ReactNode } from 'react';

vi.mock('@shared/config/runtime-config', () => ({
  runtimeConfig: {
    apiBaseUrl: '',
    apiDiagnosticsEnabled: false,
    appEnvironment: 'test',
    captchaSiteKey: undefined,
    cookieConsentEnabled: true,
    isDevelopment: true,
    publicAssetOrigin: undefined,
  },
}));

vi.mock('@tanstack/react-router', () => ({
  Link: ({ children, to }: { children: ReactNode; to: string }) => (
    <a href={typeof to === 'string' ? to : '/'}>{children}</a>
  ),
}));

function renderConsent() {
  return render(
    <ConsentProvider>
      <CookieConsentBanner />
    </ConsentProvider>,
  );
}

describe('CookieConsentBanner T-008–T-010', () => {
  beforeEach(() => {
    clearConsentChoicesForTests();
    resetLocalAnalyticsForTests();
  });

  it('shows Essential + optional categories with optional off by default', () => {
    renderConsent();
    expect(screen.getByTestId('cookie-consent-banner')).toBeInTheDocument();
    expect(screen.getByTestId('cookie-accept-all')).toBeInTheDocument();
    expect(screen.getByTestId('cookie-reject-optional')).toBeInTheDocument();
    expect(screen.getByTestId('cookie-save-choices')).toBeInTheDocument();
    const analytics = screen.getByRole('switch', { name: /analytics|تحليلية/i });
    expect(analytics).toHaveAttribute('aria-checked', 'false');
    expect(isLocalAnalyticsLoaded()).toBe(false);
  });

  it('T-010: loads local analytics only after accept all', async () => {
    const user = userEvent.setup();
    renderConsent();
    await user.click(screen.getByTestId('cookie-accept-all'));
    expect(isLocalAnalyticsLoaded()).toBe(true);
  });

  it('T-009: reject optional keeps analytics off', async () => {
    const user = userEvent.setup();
    renderConsent();
    await user.click(screen.getByTestId('cookie-reject-optional'));
    expect(isLocalAnalyticsLoaded()).toBe(false);
    expect(screen.getByTestId('cookie-consent-manage')).toBeInTheDocument();
  });
});
