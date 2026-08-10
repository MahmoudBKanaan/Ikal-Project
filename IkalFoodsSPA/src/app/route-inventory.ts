export const retainedRouteInventory = [
  { id: 'PUB-01', path: '/', shell: 'public' },
  { id: 'PUB-02', path: '/about', shell: 'public' },
  { id: 'PUB-03', path: '/brands', shell: 'public' },
  { id: 'PUB-04', path: '/brands/:brandCode', shell: 'public' },
  { id: 'PUB-05', path: '/services', shell: 'public' },
  { id: 'PUB-06', path: '/contact', shell: 'public' },
  { id: 'PUB-07', path: '/careers', shell: 'public' },
  { id: 'PUB-08', path: '/careers/:jobId', shell: 'public' },
  { id: 'PUB-09', path: '/careers/:jobId/apply', shell: 'application' },
  { id: 'PUB-13', path: '/privacy', shell: 'public' },
  { id: 'PUB-14', path: '/terms', shell: 'public' },
  { conditional: 'cookieConsent', id: 'PUB-15', path: '/cookies', shell: 'public' },
  { id: 'PUB-16', path: '/faq', shell: 'public' },
] as const;

export const explicitlyAbsentRoutes = [
  '/login',
  '/register',
  '/applicant',
  '/application-status',
] as const;

export function enabledRoutePaths(cookieConsentEnabled: boolean): readonly string[] {
  return retainedRouteInventory
    .filter((route) => !('conditional' in route) || cookieConsentEnabled)
    .map((route) => route.path);
}
