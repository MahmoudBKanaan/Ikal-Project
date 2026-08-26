import { i18n } from './i18n';
import { alternateLocale, defaultLocale, supportedLocales } from './locale-constants';
import { persistLocalePreference } from './locale-preference';

import type { SupportedLocale } from './locale-constants';

export { alternateLocale, defaultLocale, supportedLocales };
export type { SupportedLocale };
export type TextDirection = 'rtl' | 'ltr';

export function normalizeLocale(value: unknown): SupportedLocale | null {
  if (typeof value !== 'string') return null;
  const primaryLanguage = value.trim().toLowerCase().split(/[-_]/u, 1)[0];
  return primaryLanguage === 'ar' || primaryLanguage === 'en' ? primaryLanguage : null;
}

export function directionForLocale(locale: SupportedLocale): TextDirection {
  return locale === 'ar' ? 'rtl' : 'ltr';
}

export function getActiveLocale(): SupportedLocale {
  return normalizeLocale(i18n.resolvedLanguage) ?? normalizeLocale(i18n.language) ?? defaultLocale;
}

export function subscribeToLocale(onChange: () => void): () => void {
  i18n.on('languageChanged', onChange);
  return () => {
    i18n.off('languageChanged', onChange);
  };
}

export async function changeLocale(locale: SupportedLocale): Promise<void> {
  persistLocalePreference(locale);
  if (locale === getActiveLocale()) return;
  await i18n.changeLanguage(locale);
}
