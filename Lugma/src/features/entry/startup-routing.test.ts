import { describe, expect, it } from 'vitest';
import { resolveStartupDestination } from './startup-routing';

describe('resolveStartupDestination', () => {
  it('runs the first-installation flow only when entry preferences are absent', () => {
    expect(resolveStartupDestination({ locale: null, onboardingCompleted: false }, false)).toBe('/language');
    expect(resolveStartupDestination({ locale: 'ar', onboardingCompleted: false }, false)).toBe('/onboarding');
    expect(resolveStartupDestination({ locale: 'en', onboardingCompleted: true }, false)).toBe('/auth');
  });

  it('takes a restored customer to their operational destination', () => {
    expect(resolveStartupDestination({ locale: 'ar', onboardingCompleted: true }, true)).toBe('/location');
    expect(resolveStartupDestination({ locale: 'ar', onboardingCompleted: true }, true, 'outlet-1')).toBe('/home');
  });

  it('does not replay onboarding when secure session outlives local presentation preferences', () => {
    expect(resolveStartupDestination({ locale: null, onboardingCompleted: false }, true, 'outlet-1')).toBe('/home');
  });
});
