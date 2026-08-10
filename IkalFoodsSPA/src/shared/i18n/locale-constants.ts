export const supportedLocales = ['ar', 'en'] as const;
export type SupportedLocale = (typeof supportedLocales)[number];

export const defaultLocale: SupportedLocale = 'ar';
export const alternateLocale: SupportedLocale = 'en';
