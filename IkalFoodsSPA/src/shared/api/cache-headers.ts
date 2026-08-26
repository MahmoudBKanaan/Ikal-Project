/**
 * Parse Cache-Control and related headers from the running public API (L-013).
 * When headers are absent, callers apply conservative published-read defaults.
 */

export type ParsedCacheControl = Readonly<{
  noStore: boolean;
  noCache: boolean;
  privateDirective: boolean;
  publicDirective: boolean;
  maxAgeSeconds: number | null;
  sMaxAgeSeconds: number | null;
  mustRevalidate: boolean;
  raw: string | null;
}>;

function readDirectiveSeconds(directives: Map<string, string | true>, name: string): number | null {
  const value = directives.get(name);
  if (value === undefined || value === true) return null;
  const seconds = Number.parseInt(value, 10);
  return Number.isFinite(seconds) && seconds >= 0 ? seconds : null;
}

export function parseCacheControlHeader(header: string | null): ParsedCacheControl {
  if (!header || header.trim() === '') {
    return Object.freeze({
      noStore: false,
      noCache: false,
      privateDirective: false,
      publicDirective: false,
      maxAgeSeconds: null,
      sMaxAgeSeconds: null,
      mustRevalidate: false,
      raw: null,
    });
  }

  const directives = new Map<string, string | true>();
  for (const part of header.split(',')) {
    const trimmed = part.trim();
    if (!trimmed) continue;
    const separator = trimmed.indexOf('=');
    if (separator === -1) {
      directives.set(trimmed.toLowerCase(), true);
      continue;
    }
    const name = trimmed.slice(0, separator).trim().toLowerCase();
    const value = trimmed.slice(separator + 1).trim().replace(/^"|"$/gu, '');
    directives.set(name, value);
  }

  return Object.freeze({
    noStore: directives.has('no-store'),
    noCache: directives.has('no-cache'),
    privateDirective: directives.has('private'),
    publicDirective: directives.has('public'),
    maxAgeSeconds: readDirectiveSeconds(directives, 'max-age'),
    sMaxAgeSeconds: readDirectiveSeconds(directives, 's-maxage'),
    mustRevalidate: directives.has('must-revalidate'),
    raw: header,
  });
}

export function readCacheControlFromResponse(response: Response | undefined): ParsedCacheControl {
  return parseCacheControlHeader(response?.headers.get('Cache-Control') ?? null);
}

/**
 * Convert backend Cache-Control into React Query timing.
 * - no-store / private → no client cache
 * - max-age → staleTime
 * - no-cache → stale immediately but allow short GC for in-memory UX
 * - must-revalidate → use max-age, then require a backend revalidation once stale
 */
export function cacheTimingsFromHeaders(
  control: ParsedCacheControl,
  options: Readonly<{
    /** Used when the backend omits Cache-Control on published GETs. */
    defaultMaxAgeSeconds: number;
    /** Hard cap so a misconfigured header cannot pin content for hours. */
    maxAllowedAgeSeconds?: number;
  }>,
): Readonly<{ staleTimeMs: number; gcTimeMs: number; allowCache: boolean }> {
  const cap = options.maxAllowedAgeSeconds ?? 300;

  if (control.noStore || control.privateDirective) {
    return Object.freeze({ staleTimeMs: 0, gcTimeMs: 0, allowCache: false });
  }

  if (control.noCache) {
    return Object.freeze({ staleTimeMs: 0, gcTimeMs: 30_000, allowCache: true });
  }

  const maxAge =
    control.maxAgeSeconds ??
    control.sMaxAgeSeconds ??
    (control.raw === null ? options.defaultMaxAgeSeconds : 0);
  const bounded = Math.min(Math.max(0, maxAge), cap);

  return Object.freeze({
    staleTimeMs: bounded * 1000,
    gcTimeMs: Math.max(bounded * 1000, 30_000),
    allowCache: true,
  });
}
