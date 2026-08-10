import { localizedQueryKey } from '@shared/api/locale-query-key';
import {
  alternateLocale,
  defaultLocale,
  directionForLocale,
  normalizeLocale,
} from '@shared/i18n/locale';
import { readBackendLocaleMetadata } from '@shared/i18n/locale-metadata';

describe('Arabic-first locale foundation', () => {
  it('defines Arabic as default and English as alternate', () => {
    expect(defaultLocale).toBe('ar');
    expect(alternateLocale).toBe('en');
    expect(directionForLocale('ar')).toBe('rtl');
    expect(directionForLocale('en')).toBe('ltr');
  });

  it('normalizes supported regional tags and rejects malformed values', () => {
    expect(normalizeLocale('ar-SA')).toBe('ar');
    expect(normalizeLocale('EN_us')).toBe('en');
    expect(normalizeLocale('javascript:alert(1)')).toBeNull();
    expect(normalizeLocale({ locale: 'ar' })).toBeNull();
  });

  it('reads backend metadata without trusting contradictory direction', () => {
    expect(
      readBackendLocaleMetadata({ meta: { direction: 'LTR', locale: 'ar-SA' } }, 'en'),
    ).toEqual({ direction: 'rtl', locale: 'ar' });
    expect(readBackendLocaleMetadata({ meta: { direction: '<bad>', locale: [] } }, 'en')).toEqual({
      direction: 'ltr',
      locale: 'en',
    });
    expect(readBackendLocaleMetadata('malformed', 'ar')).toEqual({
      direction: 'rtl',
      locale: 'ar',
    });
  });

  it('separates otherwise identical query keys by locale', () => {
    const arabic = localizedQueryKey('ar', 'page', 'home');
    const english = localizedQueryKey('en', 'page', 'home');
    expect(arabic).not.toEqual(english);
    expect(arabic).toEqual(['locale', 'ar', 'page', 'home']);
    expect(english).toEqual(['locale', 'en', 'page', 'home']);
  });
});

describe('X-001 locale and direction', () => {
  it.each([
    ['ar', 'rtl'],
    ['en', 'ltr'],
  ] as const)('directionForLocale(%s) is %s', (locale, direction) => {
    expect(directionForLocale(locale)).toBe(direction);
  });

  it('never trusts client-supplied direction over locale identity', () => {
    // Backend claims LTR for Arabic — UI still forces rtl from locale.
    expect(
      readBackendLocaleMetadata({ meta: { locale: 'ar', direction: 'ltr' } }, 'en').direction,
    ).toBe('rtl');
  });

  it('round-trips normalizeLocale for bare and regional tags', () => {
    for (const raw of ['ar', 'AR', 'ar-SA', 'en', 'en-GB', 'EN-us']) {
      const normalized = normalizeLocale(raw);
      expect(normalized === 'ar' || normalized === 'en').toBe(true);
      expect(directionForLocale(normalized!)).toMatch(/^(rtl|ltr)$/u);
    }
  });
});
