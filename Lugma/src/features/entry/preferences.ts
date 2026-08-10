import AsyncStorage from '@react-native-async-storage/async-storage';
import type { AppLocale } from '@/shared/i18n/locale';

const LANGUAGE_KEY = 'luqma.presentation.language';
const ONBOARDING_KEY = 'luqma.onboarding.completed.v1';

export interface EntryPreferences { locale: AppLocale | null; onboardingCompleted: boolean }
export async function readEntryPreferences(): Promise<EntryPreferences> {
  const [locale, onboarding] = await Promise.all([AsyncStorage.getItem(LANGUAGE_KEY), AsyncStorage.getItem(ONBOARDING_KEY)]);
  return { locale: locale === 'ar' || locale === 'en' ? locale : null, onboardingCompleted: onboarding === 'true' };
}
export async function completeOnboarding(): Promise<void> { await AsyncStorage.setItem(ONBOARDING_KEY, 'true'); }
