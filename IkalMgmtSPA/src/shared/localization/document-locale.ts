import type {
  ApiDirection,
  ApiLocale,
} from "@shared/api/contracts/api-response";

export function directionForLocale(locale: ApiLocale): ApiDirection {
  return locale === "ar" ? "RTL" : "LTR";
}

export function applyDocumentLocale(
  locale: ApiLocale,
  direction = directionForLocale(locale),
): void {
  document.documentElement.lang = locale;
  document.documentElement.dir = direction === "RTL" ? "rtl" : "ltr";
}
