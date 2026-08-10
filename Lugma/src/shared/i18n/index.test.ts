import { describe, expect, it } from 'vitest';
import { normalizeLocale } from './locale';

describe('normalizeLocale', () => {
  it('defaults to Arabic and normalizes supported English variants', () => {
    expect(normalizeLocale()).toBe('ar');
    expect(normalizeLocale('ar-SA')).toBe('ar');
    expect(normalizeLocale('en-US')).toBe('en');
  });
});
