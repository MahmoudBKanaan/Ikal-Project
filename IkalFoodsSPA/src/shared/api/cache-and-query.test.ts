import { QueryClient } from '@tanstack/react-query';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import {
  buildPublicQueryOptions,
  cacheDomainForOperation,
  cancelObsoletePublicQueries,
  clearApiDiagnostics,
  createPublicQueryClientDefaults,
  getApiDiagnosticsSnapshot,
  isNeverCacheDomain,
  NEVER_CACHE_DOMAINS,
  parseCacheControlHeader,
  publicKeys,
  publicQueryKey,
  publishedReadCachePolicy,
  recordApiDiagnostic,
  routesForPathname,
  runPublicOperation,
} from './public-client';

describe('L-013 published-read cache headers', () => {
  it('U-004: published page/brand/job defaults revalidate within 30s without IFM credentials', () => {
    const page = publishedReadCachePolicy('page');
    const brand = publishedReadCachePolicy('brand');
    const job = publishedReadCachePolicy('job');
    expect(page.staleTime).toBe(30_000);
    expect(brand.staleTime).toBe(30_000);
    expect(job.staleTime).toBe(30_000);
    const hero = publishedReadCachePolicy(
      'hero',
      'public, max-age=30, must-revalidate',
    );
    expect(hero.staleTime).toBe(30_000);
    expect(hero.persistence).toBe('forbidden');
    expect(cacheDomainForOperation('listPublicHeroImages')).toBe('hero');
    expect(publicKeys.hero('en', 'LUQMA')[2]).toBe('hero');
    // Public reads never persist and never require management cookies.
    expect(page.persistence).toBe('forbidden');
    expect(brand.persistence).toBe('forbidden');
    expect(job.persistence).toBe('forbidden');
  });

  it('U-007: legal documents revalidate on a shorter window than pages', () => {
    const legal = publishedReadCachePolicy('legal');
    expect(legal.staleTime).toBe(15_000);
    expect(legal.persistence).toBe('forbidden');
  });

  it('parses Cache-Control and maps max-age to staleTime', () => {
    const parsed = parseCacheControlHeader('public, max-age=60');
    expect(parsed.maxAgeSeconds).toBe(60);
    expect(parsed.publicDirective).toBe(true);

    const policy = publishedReadCachePolicy('page', 'public, max-age=60');
    expect(policy.allowCache).toBe(true);
    expect(policy.staleTime).toBe(60_000);
    expect(policy.persistence).toBe('forbidden');

    const revalidated = publishedReadCachePolicy(
      'page',
      'public, max-age=30, must-revalidate',
    );
    expect(revalidated.staleTime).toBe(30_000);
  });

  it('treats no-store as non-cacheable and uses defaults when headers are absent', () => {
    expect(publishedReadCachePolicy('brand', 'no-store').allowCache).toBe(false);
    expect(publishedReadCachePolicy('brand', 'no-store').gcTime).toBe(0);

    const absent = publishedReadCachePolicy('page', null);
    expect(absent.staleTime).toBe(30_000);
    expect(createPublicQueryClientDefaults().queries.staleTime).toBe(30_000);
  });

  it('keeps legal reads on a shorter default and revalidates on no-cache', () => {
    const legal = publishedReadCachePolicy('legal', null);
    expect(legal.staleTime).toBe(15_000);
    expect(publishedReadCachePolicy('legal', 'no-cache').refetchOnWindowFocus).toBe(true);
  });
});

describe('L-014 never-cache private artifacts', () => {
  it('marks contact, application, upload, scan, and PII domains as never-cache', () => {
    for (const domain of NEVER_CACHE_DOMAINS) {
      expect(isNeverCacheDomain(domain)).toBe(true);
    }
    expect(cacheDomainForOperation('submit_1')).toBe('contact-write');
    expect(cacheDomainForOperation('submit')).toBe('application-write');
    expect(cacheDomainForOperation('create')).toBe('cv-upload');
    expect(cacheDomainForOperation('complete')).toBe('cv-complete');
    expect(createPublicQueryClientDefaults().mutations.gcTime).toBe(0);
  });

  it('refuses to build query options for never-cache domains and write operations', () => {
    expect(() =>
      buildPublicQueryOptions({
        locale: 'en',
        domain: 'contact-write',
        route: 'contact',
        operationName: 'submit_1',
        invoke: () => Promise.reject(new Error('nope')),
        parseData: (data) => data,
      }),
    ).toThrow(/never-cache|not cacheable/i);

    expect(() =>
      buildPublicQueryOptions({
        locale: 'en',
        domain: 'page',
        route: 'contact',
        operationName: 'create',
        invoke: () => Promise.reject(new Error('nope')),
        parseData: (data) => data,
      }),
    ).toThrow(/not cacheable/i);
  });
});

describe('L-015 structured query keys', () => {
  it('includes locale, route, identifier, page, filter, and sort as applicable', () => {
    expect(publicKeys.page('ar', 'home', 'home')).toEqual([
      'locale',
      'ar',
      'page',
      'home',
      { slug: 'home', operation: 'getPage' },
    ]);

    expect(
      publicKeys.jobs('en', { query: 'chef', page: 0, sort: 'newest' }),
    ).toEqual([
      'locale',
      'en',
      'job-list',
      'careers',
      { query: 'chef', page: 0, sort: 'newest', operation: 'list' },
    ]);

    expect(
      publicQueryKey({
        locale: 'en',
        domain: 'brand',
        route: 'brand-detail',
        params: {
          brandCode: 'shhala',
          id: 'shhala',
          filter: { b: 1, a: true },
        },
      })[4].filter,
    ).toEqual({ a: true, b: 1 });
  });
});

describe('X-009 cache separation by locale and route parameters', () => {
  it('never shares cache keys across ar/en for the same resource', () => {
    const arHome = publicKeys.page('ar', 'home', 'home');
    const enHome = publicKeys.page('en', 'home', 'home');
    expect(arHome).not.toEqual(enHome);
    expect(arHome[0]).toBe('locale');
    expect(arHome[1]).toBe('ar');
    expect(enHome[1]).toBe('en');

    const arJob = publicKeys.job('ar', 'job-1');
    const enJob = publicKeys.job('en', 'job-1');
    expect(arJob).not.toEqual(enJob);
  });

  it('separates brand detail and brand list keys', () => {
    const list = publicKeys.brands('en');
    const detail = publicKeys.brand('en', 'SHABAB');
    expect(list[3]).toBe('brands');
    expect(detail[3]).toBe('brand-detail');
    expect(list).not.toEqual(detail);
  });

  it('separates careers list keys by query and page params', () => {
    const base = publicKeys.jobs('en', {});
    const searched = publicKeys.jobs('en', { query: 'chef' });
    const paged = publicKeys.jobs('en', { query: 'chef', page: 2 });
    expect(base).not.toEqual(searched);
    expect(searched).not.toEqual(paged);
    expect(searched[4]).toMatchObject({ query: 'chef', operation: 'list' });
    expect(paged[4]).toMatchObject({ query: 'chef', page: 2 });
  });

  it('separates legal documents by type and locale', () => {
    const privacyAr = publicKeys.legal('ar', 'privacy', 'PRIVACY_POLICY');
    const privacyEn = publicKeys.legal('en', 'privacy', 'PRIVACY_POLICY');
    const termsEn = publicKeys.legal('en', 'terms', 'TERMS_AND_CONDITIONS');
    expect(privacyAr).not.toEqual(privacyEn);
    expect(privacyEn).not.toEqual(termsEn);
  });

  it('cancels the other locale partition when activeLocale is set', async () => {
    const client = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    });
    const arAborted = vi.fn();
    const enActive = vi.fn();

    const arFetch = client
      .fetchQuery({
        queryKey: publicKeys.page('ar', 'home', 'home'),
        queryFn: ({ signal }) =>
          new Promise((_resolve, reject) => {
            signal.addEventListener('abort', () => {
              arAborted();
              reject(new DOMException('Aborted', 'AbortError'));
            });
          }),
      })
      .catch(() => undefined);

    void client.fetchQuery({
      queryKey: publicKeys.page('en', 'home', 'home'),
      queryFn: ({ signal }) =>
        new Promise((resolve) => {
          signal.addEventListener('abort', () => {
            enActive();
          });
          resolve({ ok: true });
        }),
    });

    await cancelObsoletePublicQueries(client, {
      activeRoutes: ['home'],
      activeLocale: 'en',
    });
    await arFetch;

    expect(arAborted).toHaveBeenCalled();
    expect(enActive).not.toHaveBeenCalled();
  });
});

describe('L-016 cancel obsolete requests', () => {
  it('maps pathnames to route scopes and cancels non-active public queries', async () => {
    expect(routesForPathname('/careers/abc/apply')).toEqual([
      'job-application',
      'job-detail',
      'careers',
    ]);
    expect(routesForPathname('/brands/x')).toEqual(['brand-detail', 'brands']);

    const client = new QueryClient({
      defaultOptions: { queries: { retry: false } },
    });
    const obsolete = vi.fn();
    const active = vi.fn();

    const obsoleteFetch = client
      .fetchQuery({
        queryKey: publicKeys.page('en', 'about', 'about'),
        queryFn: ({ signal }) =>
          new Promise((_resolve, reject) => {
            signal.addEventListener('abort', () => {
              obsolete();
              reject(new DOMException('Aborted', 'AbortError'));
            });
          }),
      })
      .catch(() => undefined);

    const activeFetch = client.fetchQuery({
      queryKey: publicKeys.page('en', 'home', 'home'),
      queryFn: ({ signal }) =>
        new Promise((resolve) => {
          signal.addEventListener('abort', () => {
            active();
          });
          resolve({ ok: true });
        }),
    });

    await cancelObsoletePublicQueries(client, {
      activeRoutes: ['home'],
      activeLocale: 'en',
    });
    await Promise.all([obsoleteFetch, activeFetch]);

    expect(obsolete).toHaveBeenCalled();
    expect(active).not.toHaveBeenCalled();
  });
});

describe('L-017 safe diagnostics', () => {
  beforeEach(() => {
    clearApiDiagnostics();
  });

  it('records only operation names, phases, status, request IDs, and duration', async () => {
    const requestId = '30000000-0000-4000-8000-000000000001';
    await runPublicOperation(
      () =>
        Promise.resolve({
          data: {
            success: true,
            data: { slug: 'home' },
            error: null,
            meta: {
              requestId,
              timestamp: '2026-08-02T12:00:00Z',
              locale: 'en',
              direction: 'LTR',
            },
          },
          response: new Response(null, {
            status: 200,
            headers: { 'X-Request-Id': requestId },
          }),
        }),
      (data) => data as { slug: string },
      { operationName: 'getPage', requestedLocale: 'en' },
    );

    const snapshot = getApiDiagnosticsSnapshot();
    expect(snapshot.length).toBeGreaterThanOrEqual(2);
    expect(snapshot.some((entry) => entry.phase === 'request' && entry.operationName === 'getPage')).toBe(
      true,
    );
    expect(
      snapshot.some(
        (entry) =>
          entry.phase === 'response' &&
          entry.operationName === 'getPage' &&
          entry.status === 200 &&
          entry.requestId === requestId,
      ),
    ).toBe(true);

    for (const entry of snapshot) {
      expect(entry).not.toHaveProperty('body');
      expect(entry).not.toHaveProperty('url');
      expect(entry).not.toHaveProperty('headers');
    }

    recordApiDiagnostic({
      operationName: 'getPage',
      phase: 'response',
      requestId,
      status: 200,
    });
    expect(getApiDiagnosticsSnapshot()[0]).not.toHaveProperty('body');
  });
});
