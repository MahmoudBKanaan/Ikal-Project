import type { EntryPreferences } from './preferences';

export type StartupDestination = '/language' | '/onboarding' | '/auth' | '/location' | '/home';

export function resolveStartupDestination(
  preferences: EntryPreferences,
  authenticated: boolean,
  outletId?: string,
): StartupDestination {
  if (authenticated) return outletId ? '/home' : '/location';
  if (!preferences.locale) return '/language';
  if (!preferences.onboardingCompleted) return '/onboarding';
  return '/auth';
}
