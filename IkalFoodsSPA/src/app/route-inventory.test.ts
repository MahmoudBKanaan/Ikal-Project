import {
  enabledRoutePaths,
  explicitlyAbsentRoutes,
  retainedRouteInventory,
} from './route-inventory';

describe('canonical public route inventory', () => {
  it('contains every retained route with the application route on its focused shell', () => {
    expect(retainedRouteInventory.map(({ path }) => path)).toEqual([
      '/',
      '/about',
      '/brands',
      '/brands/:brandCode',
      '/services',
      '/contact',
      '/careers',
      '/careers/:jobId',
      '/careers/:jobId/apply',
      '/privacy',
      '/terms',
      '/cookies',
      '/faq',
    ]);
    expect(retainedRouteInventory.find(({ id }) => id === 'PUB-09')?.shell).toBe('application');
  });

  it('registers Cookies only when consent functionality is enabled', () => {
    expect(enabledRoutePaths(false)).not.toContain('/cookies');
    expect(enabledRoutePaths(true)).toContain('/cookies');
  });

  it('keeps applicant account and status routes explicitly absent', () => {
    expect(explicitlyAbsentRoutes).toEqual([
      '/login',
      '/register',
      '/applicant',
      '/application-status',
    ]);
    for (const path of explicitlyAbsentRoutes) {
      expect(retainedRouteInventory.some((route) => (route.path as string) === path)).toBe(false);
    }
  });
});
