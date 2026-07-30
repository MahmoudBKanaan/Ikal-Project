import type { ApiLocale } from "@shared/api/contracts/api-response";

const LOCALE_PREFERENCE_KEY = "ikal-ifm.preference.locale";

export function readLocalePreference(
  storage: Pick<Storage, "getItem"> = localStorage,
): ApiLocale {
  const value = storage.getItem(LOCALE_PREFERENCE_KEY);
  return value === "ar" || value === "en" ? value : "ar";
}

export function writeLocalePreference(
  locale: ApiLocale,
  storage: Pick<Storage, "setItem"> = localStorage,
): void {
  storage.setItem(LOCALE_PREFERENCE_KEY, locale);
}
