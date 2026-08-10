export type PublicNavigationDestination = 'home' | 'brands' | 'careers' | 'contact' | 'more';

const moreDestinationPaths = new Set([
  '/about',
  '/services',
  '/privacy',
  '/terms',
  '/cookies',
  '/faq',
]);

function normalizePathname(pathname: string): string {
  if (pathname === '/') return pathname;
  return pathname.replace(/\/+$/u, '') || '/';
}

export function getActivePublicDestination(pathname: string): PublicNavigationDestination | null {
  const normalizedPathname = normalizePathname(pathname);

  if (normalizedPathname === '/') return 'home';
  if (/^\/brands(?:\/|$)/u.test(normalizedPathname)) return 'brands';
  if (/^\/careers(?:\/|$)/u.test(normalizedPathname)) return 'careers';
  if (normalizedPathname === '/contact') return 'contact';
  if (moreDestinationPaths.has(normalizedPathname)) return 'more';

  return null;
}
