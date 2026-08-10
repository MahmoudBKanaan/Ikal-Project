import {
  formatBackendInstant,
  parseBackendInstant,
  riyadhTimeZone,
} from '@shared/i18n/backend-instant';
import { resources } from '@shared/i18n/i18n';
import { localizationStressCases } from '@shared/i18n/localization-stress';
import { networkStateKey, validationFallbackKey } from '@shared/i18n/localized-fallbacks';

function leafKeys(value: unknown, prefix = ''): string[] {
  if (typeof value !== 'object' || value === null || Array.isArray(value)) return [prefix];
  return Object.entries(value).flatMap(([key, child]) =>
    leafKeys(child, prefix ? `${prefix}.${key}` : key),
  );
}

describe('localized date and interface content', () => {
  it('formats explicit backend instants in Gregorian Asia/Riyadh time', () => {
    const value = '2026-08-01T14:21:44Z';
    const arabic = formatBackendInstant(value, 'ar');
    const english = formatBackendInstant(value, 'en');

    expect(riyadhTimeZone).toBe('Asia/Riyadh');
    expect(arabic).toContain('٢٠٢٦');
    expect(arabic).toContain('١٧:٢١:٤٤');
    expect(english).toContain('01 Aug 2026');
    expect(english).toContain('17:21:44');
    expect(english).toContain('GMT+3');
  });

  it('rejects ambiguous, local-only and invalid date values', () => {
    expect(parseBackendInstant('2026-08-01T14:21:44')).toBeNull();
    expect(parseBackendInstant('not-a-date')).toBeNull();
    expect(parseBackendInstant(null)).toBeNull();
  });

  it('provides stable validation and network fallback keys', () => {
    expect(validationFallbackKey('REQUIRED')).toBe('validation.required');
    expect(validationFallbackKey('UNKNOWN_BACKEND_CODE')).toBe('validation.fallback');
    expect(validationFallbackKey({ code: 'REQUIRED' })).toBe('validation.fallback');
    expect(networkStateKey('offline')).toBe('network.offline');
  });

  it('keeps Arabic and English interface catalogs structurally identical and nonempty', () => {
    const arabic = resources.ar.translation;
    const english = resources.en.translation;
    expect(leafKeys(arabic).sort()).toEqual(leafKeys(english).sort());
    for (const value of [
      ...Object.values(arabic.validation),
      ...Object.values(english.validation),
    ]) {
      expect(value.trim()).not.toBe('');
    }
  });

  it('retains long, diacritic and mixed-direction acceptance fixtures', () => {
    expect(localizationStressCases.longArabic.length).toBeGreaterThan(100);
    expect(localizationStressCases.longEnglish.length).toBeGreaterThan(150);
    expect(localizationStressCases.arabicDiacritics).toMatch(/[\u064B-\u065F]/u);
    expect(localizationStressCases.mixedDirection).toMatch(/[\u0600-\u06FF].*[A-Za-z]/u);
    expect(localizationStressCases.mixedFilename).toContain('.pdf');
  });
});
