import { describe, expect, it } from 'vitest';

import { getActivePublicDestination } from './public-navigation';

describe('getActivePublicDestination', () => {
  it.each([
    ['/', 'home'],
    ['/brands', 'brands'],
    ['/brands/SHABAB', 'brands'],
    ['/careers', 'careers'],
    ['/careers/job-id', 'careers'],
    ['/contact', 'contact'],
    ['/about', 'about'],
    ['/services', 'services'],
    ['/privacy', 'faq'],
    ['/terms', 'faq'],
    ['/cookies', 'cookies'],
    ['/faq', 'faq'],
  ] as const)('maps %s to %s', (pathname, destination) => {
    expect(getActivePublicDestination(pathname)).toBe(destination);
  });

  it('normalizes trailing slashes and leaves unavailable paths unselected', () => {
    expect(getActivePublicDestination('/brands/SHABAB/')).toBe('brands');
    expect(getActivePublicDestination('/privacy/')).toBe('faq');
    expect(getActivePublicDestination('/terms/')).toBe('faq');
    expect(getActivePublicDestination('/missing')).toBeNull();
  });
});

describe('X-001 navigation active state', () => {
  it('keeps job application under careers destination (focused shell still maps careers)', () => {
    expect(getActivePublicDestination('/careers/job-1/apply')).toBe('careers');
  });

  it('does not activate public destinations for design-system or account paths', () => {
    expect(getActivePublicDestination('/__design-system')).toBeNull();
    expect(getActivePublicDestination('/login')).toBeNull();
    expect(getActivePublicDestination('/applicant')).toBeNull();
  });

  it('treats nested brand and career detail paths as their section destinations', () => {
    expect(getActivePublicDestination('/brands/ACME/')).toBe('brands');
    expect(getActivePublicDestination('/careers/uuid-here/')).toBe('careers');
  });
});
