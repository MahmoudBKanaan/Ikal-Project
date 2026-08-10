/**
 * Local cookie consent model (T-007–T-010).
 * Active only when runtimeConfig.cookieConsentEnabled is true.
 */

export type ConsentCategoryId = 'essential' | 'analytics' | 'preferences';

export type ConsentCategoryDefinition = Readonly<{
  id: ConsentCategoryId;
  essential: boolean;
  /** Optional categories always start false (T-009). */
  defaultEnabled: boolean;
}>;

export const CONSENT_CATEGORIES: readonly ConsentCategoryDefinition[] = Object.freeze([
  Object.freeze({
    id: 'essential' as const,
    essential: true,
    defaultEnabled: true,
  }),
  Object.freeze({
    id: 'analytics' as const,
    essential: false,
    defaultEnabled: false,
  }),
  Object.freeze({
    id: 'preferences' as const,
    essential: false,
    defaultEnabled: false,
  }),
]);

export type ConsentChoices = Readonly<{
  essential: true;
  analytics: boolean;
  preferences: boolean;
  /** ISO timestamp when choices were last saved (local only). */
  decidedAt: string | null;
  version: 1;
}>;

export function createDefaultConsentChoices(): ConsentChoices {
  return Object.freeze({
    essential: true,
    analytics: false,
    preferences: false,
    decidedAt: null,
    version: 1 as const,
  });
}

export function acceptAllConsentChoices(now = new Date().toISOString()): ConsentChoices {
  return Object.freeze({
    essential: true,
    analytics: true,
    preferences: true,
    decidedAt: now,
    version: 1 as const,
  });
}

export function rejectOptionalConsentChoices(now = new Date().toISOString()): ConsentChoices {
  return Object.freeze({
    essential: true,
    analytics: false,
    preferences: false,
    decidedAt: now,
    version: 1 as const,
  });
}

export function saveConsentChoices(
  patch: Readonly<{ analytics: boolean; preferences: boolean }>,
  now = new Date().toISOString(),
): ConsentChoices {
  return Object.freeze({
    essential: true,
    analytics: patch.analytics,
    preferences: patch.preferences,
    decidedAt: now,
    version: 1 as const,
  });
}

export function hasUserDecided(choices: ConsentChoices): boolean {
  return Boolean(choices.decidedAt);
}

/** Optional analytics scripts may load only after explicit analytics consent (T-010). */
export function mayLoadOptionalAnalytics(choices: ConsentChoices): boolean {
  return choices.analytics && hasUserDecided(choices);
}

export const CONSENT_STORAGE_KEY = 'ikal.public.cookie-consent.v1';
