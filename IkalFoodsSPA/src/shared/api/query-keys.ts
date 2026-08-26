import type { PublicCacheDomain } from './cache-policy';
import type { SupportedLocale } from '@shared/i18n/locale';

/**
 * Structured public query keys (L-015).
 * Shape: ['locale', locale, domain, route, params]
 * Params carry identifier, page, filter, and sort only when applicable.
 */

export type PublicQueryRoute =
  | 'home'
  | 'about'
  | 'brands'
  | 'brand-detail'
  | 'services'
  | 'contact'
  | 'careers'
  | 'job-detail'
  | 'job-application'
  | 'privacy'
  | 'terms'
  | 'cookies'
  | 'faq'
  | 'shared';

export type PublicQueryParams = Readonly<{
  id?: string;
  slug?: string;
  brandCode?: string;
  jobId?: string;
  legalType?: string;
  page?: number;
  pageSize?: number;
  filter?: Readonly<Record<string, string | number | boolean | null | undefined>>;
  sort?: string;
  query?: string;
  operation?: string;
}>;

export type PublicQueryKey = readonly [
  'locale',
  SupportedLocale,
  PublicCacheDomain,
  PublicQueryRoute,
  PublicQueryParams,
];

function freezeParams(params: PublicQueryParams): PublicQueryParams {
  const filter = params.filter
    ? Object.freeze(
        Object.fromEntries(
          Object.entries(params.filter)
            .filter(([, value]) => value !== undefined)
            .sort(([left], [right]) => left.localeCompare(right)),
        ),
      )
    : undefined;

  return Object.freeze({
    ...(params.id !== undefined ? { id: params.id } : {}),
    ...(params.slug !== undefined ? { slug: params.slug } : {}),
    ...(params.brandCode !== undefined ? { brandCode: params.brandCode } : {}),
    ...(params.jobId !== undefined ? { jobId: params.jobId } : {}),
    ...(params.legalType !== undefined ? { legalType: params.legalType } : {}),
    ...(params.page !== undefined ? { page: params.page } : {}),
    ...(params.pageSize !== undefined ? { pageSize: params.pageSize } : {}),
    ...(filter !== undefined ? { filter } : {}),
    ...(params.sort !== undefined ? { sort: params.sort } : {}),
    ...(params.query !== undefined ? { query: params.query } : {}),
    ...(params.operation !== undefined ? { operation: params.operation } : {}),
  });
}

export function publicQueryKey(input: {
  locale: SupportedLocale;
  domain: PublicCacheDomain;
  route: PublicQueryRoute;
  params?: PublicQueryParams;
}): PublicQueryKey {
  return Object.freeze([
    'locale',
    input.locale,
    input.domain,
    input.route,
    freezeParams(input.params ?? {}),
  ]);
}

/** Legacy multi-part key helper; prefer publicQueryKey for route/id/filter segmentation. */
export function localizedQueryKey(
  locale: SupportedLocale,
  ...parts: readonly (boolean | number | string | null | undefined | Readonly<Record<string, unknown>>)[]
): readonly ['locale', SupportedLocale, ...typeof parts] {
  return ['locale', locale, ...parts] as const;
}

export function isQueryForLocale(queryKey: readonly unknown[], locale: SupportedLocale): boolean {
  return queryKey[0] === 'locale' && queryKey[1] === locale;
}

export function isPublicQueryKey(queryKey: readonly unknown[]): queryKey is PublicQueryKey {
  return (
    queryKey.length >= 5 &&
    queryKey[0] === 'locale' &&
    (queryKey[1] === 'ar' || queryKey[1] === 'en') &&
    typeof queryKey[2] === 'string' &&
    typeof queryKey[3] === 'string' &&
    typeof queryKey[4] === 'object' &&
    queryKey[4] !== null
  );
}

export function isQueryForRoute(
  queryKey: readonly unknown[],
  route: PublicQueryRoute,
): boolean {
  return isPublicQueryKey(queryKey) && queryKey[3] === route;
}

export function isQueryForDomain(
  queryKey: readonly unknown[],
  domain: PublicCacheDomain,
): boolean {
  return isPublicQueryKey(queryKey) && queryKey[2] === domain;
}

/** Convenience builders for retained public routes. */
export const publicKeys = {
  page: (locale: SupportedLocale, route: PublicQueryRoute, slug: string) =>
    publicQueryKey({ locale, domain: 'page', route, params: { slug, operation: 'getPage' } }),
  hero: (locale: SupportedLocale, brandCode: string) =>
    publicQueryKey({
      locale,
      domain: 'hero',
      route: 'home',
      params: { brandCode, id: brandCode, operation: 'listPublicHeroImages' },
    }),
  brands: (locale: SupportedLocale) =>
    publicQueryKey({
      locale,
      domain: 'brand',
      route: 'brands',
      params: { operation: 'listBrands' },
    }),
  brand: (locale: SupportedLocale, brandCode: string) =>
    publicQueryKey({
      locale,
      domain: 'brand',
      route: 'brand-detail',
      params: { brandCode, id: brandCode, operation: 'getBrand' },
    }),
  brandMenu: (locale: SupportedLocale, brandCode: string) =>
    publicQueryKey({
      locale,
      domain: 'brand-menu',
      route: 'brand-detail',
      params: { brandCode, id: brandCode, operation: 'getBrandMenu' },
    }),
  jobs: (
    locale: SupportedLocale,
    params: Readonly<{ query?: string; page?: number; sort?: string }> = {},
  ) =>
    publicQueryKey({
      locale,
      domain: 'job-list',
      route: 'careers',
      params: {
        query: params.query,
        page: params.page,
        sort: params.sort,
        operation: 'list',
      },
    }),
  job: (locale: SupportedLocale, jobId: string, route: PublicQueryRoute = 'job-detail') =>
    publicQueryKey({
      locale,
      domain: 'job',
      route,
      params: { jobId, id: jobId, operation: 'get' },
    }),
  legal: (locale: SupportedLocale, route: PublicQueryRoute, legalType: string) =>
    publicQueryKey({
      locale,
      domain: 'legal',
      route,
      params: { legalType, id: legalType, operation: 'getLegalDocument' },
    }),
} as const;
