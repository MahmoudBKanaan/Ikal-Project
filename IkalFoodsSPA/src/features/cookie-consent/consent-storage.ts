/**
 * Consent preference persistence (local only, non-PII).
 * Used only when cookie consent mode is enabled.
 */

import {
  CONSENT_STORAGE_KEY,
  createDefaultConsentChoices,
  type ConsentChoices,
} from './consent-model';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

export function readConsentChoices(): ConsentChoices {
  if (typeof localStorage === 'undefined') return createDefaultConsentChoices();
  try {
    const raw = localStorage.getItem(CONSENT_STORAGE_KEY);
    if (!raw) return createDefaultConsentChoices();
    const parsed: unknown = JSON.parse(raw);
    if (!isRecord(parsed) || parsed.version !== 1) return createDefaultConsentChoices();
    return Object.freeze({
      essential: true as const,
      analytics: parsed.analytics === true,
      preferences: parsed.preferences === true,
      decidedAt: typeof parsed.decidedAt === 'string' ? parsed.decidedAt : null,
      version: 1 as const,
    });
  } catch {
    return createDefaultConsentChoices();
  }
}

export function writeConsentChoices(choices: ConsentChoices): void {
  if (typeof localStorage === 'undefined') return;
  try {
    localStorage.setItem(
      CONSENT_STORAGE_KEY,
      JSON.stringify({
        version: 1,
        essential: true,
        analytics: choices.analytics,
        preferences: choices.preferences,
        decidedAt: choices.decidedAt,
      }),
    );
  } catch {
    // Quota / private mode — keep in-memory only.
  }
}

export function clearConsentChoicesForTests(): void {
  if (typeof localStorage === 'undefined') return;
  localStorage.removeItem(CONSENT_STORAGE_KEY);
}
