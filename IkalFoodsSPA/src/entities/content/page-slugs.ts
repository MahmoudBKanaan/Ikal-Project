/**
 * Canonical public page slugs for retained routes.
 * Do not substitute dev-only seed slugs (e.g. `dev-home`) as product identity (CONTRACT-NOTE M-003 / LD-017).
 */
export const CANONICAL_PAGE_SLUGS = {
  home: 'home',
  about: 'about',
  services: 'services',
  contact: 'contact',
  faq: 'faq',
} as const;

export type CanonicalPageSlug = (typeof CANONICAL_PAGE_SLUGS)[keyof typeof CANONICAL_PAGE_SLUGS];
