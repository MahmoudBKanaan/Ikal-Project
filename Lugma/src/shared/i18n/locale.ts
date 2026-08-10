export type AppLocale = 'ar' | 'en';
export function normalizeLocale(value?: string | null): AppLocale {
  return value?.toLowerCase().startsWith('en') ? 'en' : 'ar';
}
