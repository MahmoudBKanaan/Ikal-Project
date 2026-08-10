/**
 * Cookie consent banner + preferences (T-008–T-010).
 * Mount only when cookieConsentEnabled; absent otherwise (T-007).
 */

import { ConsentCategory } from '@shared/ui/forms/ConsentCategory';
import { Link } from '@tanstack/react-router';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';

import { useConsent } from './ConsentContext';

export function CookieConsentBanner() {
  const { t } = useTranslation();
  const {
    acceptAll,
    choices,
    decided,
    enabled,
    preferencesOpen,
    rejectOptional,
    saveChoices,
    setPreferencesOpen,
  } = useConsent();

  const [draftAnalytics, setDraftAnalytics] = useState(choices.analytics);
  const [draftPreferences, setDraftPreferences] = useState(choices.preferences);

  if (!enabled) return null;

  const showBanner = !decided || preferencesOpen;

  if (!showBanner) {
    return (
      <div className="cookie-consent-manage" data-testid="cookie-consent-manage">
        <button
          className="m3-button m3-button--text m3-state-layer"
          onClick={() => {
            setDraftAnalytics(choices.analytics);
            setDraftPreferences(choices.preferences);
            setPreferencesOpen(true);
          }}
          type="button"
        >
          {t('routes.cookies.manageConsent')}
        </button>
      </div>
    );
  }

  return (
    <div
      aria-labelledby="cookie-consent-title"
      className="cookie-consent-banner m3-surface-tone m3-surface-tone--container-high"
      data-testid="cookie-consent-banner"
      role="dialog"
    >
      <div className="cookie-consent-banner__copy">
        <h2 className="type-title-medium" id="cookie-consent-title">
          {t('routes.cookies.consentTitle')}
        </h2>
        <p className="type-body-medium">{t('routes.cookies.consentDescription')}</p>
        <Link className="m3-button m3-button--text m3-state-layer" to="/cookies">
          {t('routes.cookies.policyLink')}
        </Link>
      </div>

      <div className="cookie-consent-banner__categories" data-testid="cookie-consent-categories">
        <ConsentCategory
          checked
          description={t('routes.cookies.essentialDescription')}
          essential
          label={t('routes.cookies.essentialLabel')}
        />
        <ConsentCategory
          checked={draftAnalytics}
          description={t('routes.cookies.analyticsDescription')}
          label={t('routes.cookies.analyticsLabel')}
          onCheckedChange={setDraftAnalytics}
        />
        <ConsentCategory
          checked={draftPreferences}
          description={t('routes.cookies.preferencesDescription')}
          label={t('routes.cookies.preferencesLabel')}
          onCheckedChange={setDraftPreferences}
        />
      </div>

      {/* T-009: Accept and Reject have comparable filled/tonal prominence. */}
      <div className="cookie-consent-banner__actions" data-testid="cookie-consent-actions">
        <button
          className="m3-button m3-button--filled m3-state-layer"
          data-testid="cookie-accept-all"
          onClick={acceptAll}
          type="button"
        >
          {t('routes.cookies.acceptAll')}
        </button>
        <button
          className="m3-button m3-button--tonal m3-state-layer"
          data-testid="cookie-reject-optional"
          onClick={rejectOptional}
          type="button"
        >
          {t('routes.cookies.rejectOptional')}
        </button>
        <button
          className="m3-button m3-button--outlined m3-state-layer"
          data-testid="cookie-save-choices"
          onClick={() => {
            saveChoices({ analytics: draftAnalytics, preferences: draftPreferences });
          }}
          type="button"
        >
          {t('routes.cookies.saveChoices')}
        </button>
      </div>
    </div>
  );
}
