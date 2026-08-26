import { supportedLocales } from './locale-constants';

import type { SupportedLocale } from './locale-constants';

/** Non-sensitive UI preference used to restore the Public SPA language after reload. */
export const LOCALE_PREFERENCE_STORAGE_KEY = 'ikal.public.locale';

function isSupportedLocale(value: unknown): value is SupportedLocale {
  return typeof value === 'string' && supportedLocales.some((locale) => locale === value);
}

export function readLocalePreference(): SupportedLocale | null {
  try {
    const value = globalThis.localStorage.getItem(LOCALE_PREFERENCE_STORAGE_KEY);
    return isSupportedLocale(value) ? value : null;
  } catch {
    return null;
  }
}

export function persistLocalePreference(locale: SupportedLocale): void {
  try {
    globalThis.localStorage.setItem(LOCALE_PREFERENCE_STORAGE_KEY, locale);
  } catch {
    // Storage can be unavailable in privacy-restricted browser contexts.
  }
}
