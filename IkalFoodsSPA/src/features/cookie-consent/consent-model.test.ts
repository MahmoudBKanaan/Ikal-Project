import {
  acceptAllConsentChoices,
  createDefaultConsentChoices,
  mayLoadOptionalAnalytics,
  rejectOptionalConsentChoices,
  saveConsentChoices,
} from './consent-model';

describe('consent-model (T-007–T-010)', () => {
  it('T-009: optional categories default off', () => {
    const defaults = createDefaultConsentChoices();
    expect(defaults.essential).toBe(true);
    expect(defaults.analytics).toBe(false);
    expect(defaults.preferences).toBe(false);
    expect(defaults.decidedAt).toBeNull();
    expect(mayLoadOptionalAnalytics(defaults)).toBe(false);
  });

  it('T-010: analytics loads only after decided + analytics true', () => {
    expect(mayLoadOptionalAnalytics(acceptAllConsentChoices('2026-08-02T00:00:00Z'))).toBe(true);
    expect(mayLoadOptionalAnalytics(rejectOptionalConsentChoices('2026-08-02T00:00:00Z'))).toBe(
      false,
    );
    expect(
      mayLoadOptionalAnalytics(
        saveConsentChoices({ analytics: true, preferences: false }, '2026-08-02T00:00:00Z'),
      ),
    ).toBe(true);
  });
});
