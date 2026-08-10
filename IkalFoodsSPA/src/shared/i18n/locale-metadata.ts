import { defaultLocale, directionForLocale, normalizeLocale } from './locale';

import type { SupportedLocale, TextDirection } from './locale';

export type SafeLocaleMetadata = Readonly<{
  direction: TextDirection;
  locale: SupportedLocale;
}>;

function normalizeDirection(value: unknown): TextDirection | null {
  if (typeof value !== 'string') return null;
  const normalized = value.trim().toLowerCase();
  return normalized === 'rtl' || normalized === 'ltr' ? normalized : null;
}

function readRecord(value: unknown): Record<string, unknown> | null {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
    ? (value as Record<string, unknown>)
    : null;
}

export function readBackendLocaleMetadata(
  envelope: unknown,
  requestedLocale: SupportedLocale = defaultLocale,
): SafeLocaleMetadata {
  const meta = readRecord(readRecord(envelope)?.meta);
  const locale = normalizeLocale(meta?.locale) ?? requestedLocale;
  const expectedDirection = directionForLocale(locale);
  const backendDirection = normalizeDirection(meta?.direction);

  return Object.freeze({
    direction: backendDirection === expectedDirection ? backendDirection : expectedDirection,
    locale,
  });
}
