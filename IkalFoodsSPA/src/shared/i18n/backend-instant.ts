import type { SupportedLocale } from './locale';

const riyadhTimeZone = 'Asia/Riyadh';
const explicitInstantPattern = /T.*(?:Z|[+-]\d{2}:\d{2})$/u;
const localeTags: Record<SupportedLocale, string> = {
  ar: 'ar-SA-u-ca-gregory-nu-arab',
  en: 'en-GB-u-ca-gregory-nu-latn',
};

const formatters = new Map<SupportedLocale, Intl.DateTimeFormat>();

function formatterFor(locale: SupportedLocale): Intl.DateTimeFormat {
  const cached = formatters.get(locale);
  if (cached) return cached;
  const formatter = new Intl.DateTimeFormat(localeTags[locale], {
    calendar: 'gregory',
    day: '2-digit',
    hour: '2-digit',
    hourCycle: 'h23',
    minute: '2-digit',
    month: 'short',
    second: '2-digit',
    timeZone: riyadhTimeZone,
    timeZoneName: 'shortOffset',
    year: 'numeric',
  });
  formatters.set(locale, formatter);
  return formatter;
}

export function parseBackendInstant(value: unknown): Date | null {
  if (typeof value !== 'string' || !explicitInstantPattern.test(value)) return null;
  const timestamp = Date.parse(value);
  return Number.isFinite(timestamp) ? new Date(timestamp) : null;
}

export function formatBackendInstant(value: unknown, locale: SupportedLocale): string | null {
  const instant = parseBackendInstant(value);
  return instant ? formatterFor(locale).format(instant) : null;
}

export { riyadhTimeZone };
