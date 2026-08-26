export type PublicNavigationDestination =
  | 'home'
  | 'brands'
  | 'services'
  | 'careers'
  | 'contact'
  | 'about'
  | 'faq'
  | 'cookies';

function normalizePathname(pathname: string): string {
  if (pathname === '/') return pathname;
  return pathname.replace(/\/+$/u, '') || '/';
}

export function getActivePublicDestination(pathname: string): PublicNavigationDestination | null {
  const normalizedPathname = normalizePathname(pathname);

  if (normalizedPathname === '/') return 'home';
  if (/^\/brands(?:\/|$)/u.test(normalizedPathname)) return 'brands';
  if (normalizedPathname === '/services') return 'services';
  if (/^\/careers(?:\/|$)/u.test(normalizedPathname)) return 'careers';
  if (normalizedPathname === '/contact') return 'contact';
  if (normalizedPathname === '/about') return 'about';
  if (['/faq', '/privacy', '/terms'].includes(normalizedPathname)) return 'faq';
  if (normalizedPathname === '/cookies') return 'cookies';

  return null;
}
