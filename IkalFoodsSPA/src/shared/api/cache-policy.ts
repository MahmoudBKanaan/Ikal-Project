import {
  cacheTimingsFromHeaders,
  parseCacheControlHeader,
  type ParsedCacheControl,
} from './cache-headers';

/**
 * Public SPA cache policy (L-013, L-014).
 * Published reads may follow backend Cache-Control; private write-flow artifacts never cache.
 */

export type PublicCacheDomain =
  | 'page'
  | 'hero'
  | 'brand'
  | 'brand-menu'
  | 'job'
  | 'job-list'
  | 'legal'
  | 'menu-item'
  | 'contact-write'
  | 'application-write'
  | 'cv-upload'
  | 'cv-complete'
  | 'captcha'
  | 'scan'
  | 'applicant-pii';

/** Domains that must never enter React Query, localStorage, or session persistence. */
export const NEVER_CACHE_DOMAINS = [
  'contact-write',
  'application-write',
  'cv-upload',
  'cv-complete',
  'captcha',
  'scan',
  'applicant-pii',
] as const satisfies readonly PublicCacheDomain[];

const neverCacheSet = new Set<string>(NEVER_CACHE_DOMAINS);

export function isNeverCacheDomain(domain: PublicCacheDomain): boolean {
  return neverCacheSet.has(domain);
}

/** Map generated operation IDs to cache domains. */
export function cacheDomainForOperation(operationName: string): PublicCacheDomain | null {
  switch (operationName) {
    case 'getPage':
      return 'page';
    case 'listPublicHeroImages':
      return 'hero';
    case 'listBrands':
    case 'getBrand':
      return 'brand';
    case 'getBrandMenu':
      return 'brand-menu';
    case 'list':
      return 'job-list';
    case 'get':
      return 'job';
    case 'getLegalDocument':
      return 'legal';
    case 'getMenuItem':
      return 'menu-item';
    case 'submit_1':
      return 'contact-write';
    case 'submit':
      return 'application-write';
    case 'create':
      return 'cv-upload';
    case 'complete':
      return 'cv-complete';
    default:
      return null;
  }
}

/**
 * Default max-age (seconds) when the dev backend omits Cache-Control on published GETs.
 * Conservative; legal content stays shorter so terms cannot linger indefinitely.
 */
export const PUBLISHED_READ_DEFAULT_MAX_AGE_SECONDS = 30;
export const LEGAL_READ_DEFAULT_MAX_AGE_SECONDS = 15;

export type PublicQueryCachePolicy = Readonly<{
  domain: PublicCacheDomain;
  allowCache: boolean;
  staleTime: number;
  gcTime: number;
  retry: number | false;
  refetchOnWindowFocus: boolean;
  /** Explicit marker for persistence layers — always forbidden for public SPA. */
  persistence: 'forbidden';
}>;

export function publishedReadCachePolicy(
  domain: PublicCacheDomain,
  cacheControlHeader: string | null = null,
): PublicQueryCachePolicy {
  if (isNeverCacheDomain(domain)) {
    return neverCachePolicy(domain);
  }

  const control = parseCacheControlHeader(cacheControlHeader);
  const defaultMaxAge =
    domain === 'legal' ? LEGAL_READ_DEFAULT_MAX_AGE_SECONDS : PUBLISHED_READ_DEFAULT_MAX_AGE_SECONDS;
  const timings = cacheTimingsFromHeaders(control, {
    defaultMaxAgeSeconds: defaultMaxAge,
    maxAllowedAgeSeconds: domain === 'legal' ? 120 : 300,
  });

  return Object.freeze({
    domain,
    allowCache: timings.allowCache,
    staleTime: timings.staleTimeMs,
    gcTime: timings.gcTimeMs,
    retry: 1,
    // React Query only refetches on focus once stale. This keeps navigation instant while
    // ensuring backend changes are observed after the short freshness window.
    refetchOnWindowFocus: true,
    persistence: 'forbidden',
  });
}

export function neverCachePolicy(domain: PublicCacheDomain): PublicQueryCachePolicy {
  return Object.freeze({
    domain,
    allowCache: false,
    staleTime: 0,
    gcTime: 0,
    retry: false,
    refetchOnWindowFocus: false,
    persistence: 'forbidden',
  });
}

export function cachePolicyFromResponse(
  domain: PublicCacheDomain,
  response: Response | undefined,
): PublicQueryCachePolicy {
  if (isNeverCacheDomain(domain)) return neverCachePolicy(domain);
  return publishedReadCachePolicy(domain, response?.headers.get('Cache-Control') ?? null);
}

/** Assert write-flow payloads are not stored in query caches. */
export function assertNeverCacheArtifact(
  domain: PublicCacheDomain,
  artifactLabel: string,
): void {
  if (!isNeverCacheDomain(domain)) {
    throw new Error(`assertNeverCacheArtifact used for cacheable domain: ${domain}`);
  }
  void artifactLabel;
}

export function isCacheablePublishedDomain(domain: PublicCacheDomain): boolean {
  return !isNeverCacheDomain(domain);
}

export type { ParsedCacheControl };
