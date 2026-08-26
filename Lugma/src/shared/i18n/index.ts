import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Localization from 'expo-localization';
import { createInstance } from 'i18next';
import { I18nManager } from 'react-native';
import { initReactI18next } from 'react-i18next';
import { normalizeLocale, type AppLocale } from './locale';

export type { AppLocale } from './locale';
const LANGUAGE_KEY = 'luqma.presentation.language';

const resources = {
  ar: { translation: { common: { loading: 'جارٍ التحميل…', retry: 'إعادة المحاولة', unavailable: 'الخدمة غير متاحة حالياً' }, navigation: { home: 'الرئيسية', menu: 'القائمة', cart: 'السلة', orders: 'الطلبات', profile: 'الحساب' } } },
  en: { translation: { common: { loading: 'Loading…', retry: 'Try again', unavailable: 'This service is currently unavailable' }, navigation: { home: 'Home', menu: 'Menu', cart: 'Cart', orders: 'Orders', profile: 'Profile' } } },
} as const;
const appI18n = createInstance();

export async function initializeI18n(): Promise<AppLocale> {
  const saved = await AsyncStorage.getItem(LANGUAGE_KEY);
  const locale = normalizeLocale(saved ?? Localization.getLocales()[0]?.languageCode);
  await appI18n.use(initReactI18next).init({ resources, lng: locale, fallbackLng: 'ar', interpolation: { escapeValue: false } });
  const shouldRtl = locale === 'ar';
  I18nManager.allowRTL(true);
  if (I18nManager.isRTL !== shouldRtl) I18nManager.forceRTL(shouldRtl);
  return locale;
}

export async function setLocale(locale: AppLocale): Promise<boolean> {
  await AsyncStorage.setItem(LANGUAGE_KEY, locale);
  await appI18n.changeLanguage(locale);
  const requiresRestart = I18nManager.isRTL !== (locale === 'ar');
  I18nManager.forceRTL(locale === 'ar');
  return requiresRestart;
}

export function getLocale(): AppLocale { return normalizeLocale(appI18n.resolvedLanguage); }
export default appI18n;
