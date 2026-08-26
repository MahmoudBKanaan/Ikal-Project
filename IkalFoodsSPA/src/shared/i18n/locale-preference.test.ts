import {
  LOCALE_PREFERENCE_STORAGE_KEY,
  persistLocalePreference,
  readLocalePreference,
} from './locale-preference';

describe('locale preference persistence', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('round-trips each supported locale', () => {
    persistLocalePreference('en');
    expect(readLocalePreference()).toBe('en');

    persistLocalePreference('ar');
    expect(readLocalePreference()).toBe('ar');
  });

  it('ignores unsupported or malformed stored values', () => {
    localStorage.setItem(LOCALE_PREFERENCE_STORAGE_KEY, 'fr');
    expect(readLocalePreference()).toBeNull();

    localStorage.setItem(LOCALE_PREFERENCE_STORAGE_KEY, 'EN-us');
    expect(readLocalePreference()).toBeNull();
  });
});
