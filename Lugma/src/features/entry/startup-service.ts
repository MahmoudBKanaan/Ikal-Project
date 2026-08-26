import { reads } from '@/shared/api/endpoints';
export interface StartupResult { brandAvailable: boolean; mobileConfigAvailable: boolean; onboardingAvailable: boolean; degraded: boolean }

export async function loadStartupContent(): Promise<StartupResult> {
  // Brand availability is the only startup response used by the app. Mobile
  // configuration and onboarding are local today; fetching their unpublished
  // optional endpoints added two round trips whose results were discarded.
  await reads.brand<unknown>();
  return {
    brandAvailable: true,
    mobileConfigAvailable: false,
    onboardingAvailable: false,
    degraded: false,
  };
}
