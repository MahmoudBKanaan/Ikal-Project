import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative, resolve } from 'node:path';

/**
 * X-012: Prove no SPA route/feature calls management, customer-self, or provider-webhook APIs.
 * The Public SPA may only use the generated OpenAPI client against `/api/v1/public/**`.
 */

const spaRoot = process.cwd();
const generatedDir = resolve(spaRoot, 'src/shared/api/generated');
const sdkPath = resolve(generatedDir, 'sdk.gen.ts');
const openApiPath = resolve(spaRoot, 'contracts/openapi/ikal-public-api-v1.json');
const srcRoot = resolve(spaRoot, 'src');

/** Paths and surface names that must never appear in Public SPA runtime code. */
const FORBIDDEN_API_PATTERNS = [
  /\/api\/v1\/management\b/iu,
  /\/api\/v1\/customer(?:-self)?\b/iu,
  /\/api\/v1\/provider\b/iu,
  /\/api\/v1\/webhooks?\b/iu,
  /\/api\/v1\/internal\b/iu,
  /\/api\/v1\/ops\b/iu,
  /\/api\/v1\/admin\b/iu,
  /management\/api\b/iu,
  /customer-self/iu,
  /provider-webhook/iu,
] as const;

const PUBLIC_URL_PATTERN = /url:\s*['"`]([^'"`]+)['"`]/gu;
const ALLOWED_PUBLIC_PREFIX = '/api/v1/public/';

function collectSourceFiles(directory: string): string[] {
  const results: string[] = [];
  for (const entry of readdirSync(directory)) {
    const fullPath = join(directory, entry);
    const stats = statSync(fullPath);
    if (stats.isDirectory()) {
      // Generated client is checked separately; skip node_modules-like trees.
      if (entry === 'generated' || entry === 'node_modules' || entry === 'dist') continue;
      results.push(...collectSourceFiles(fullPath));
      continue;
    }
    if (/\.(ts|tsx)$/u.test(entry) && !entry.endsWith('.d.ts')) {
      results.push(fullPath);
    }
  }
  return results;
}

function extractSdkUrls(source: string): string[] {
  const urls: string[] = [];
  for (const match of source.matchAll(PUBLIC_URL_PATTERN)) {
    urls.push(match[1] ?? '');
  }
  return urls.filter(Boolean);
}

describe('X-012 public API boundary', () => {
  it('generated SDK only targets /api/v1/public/** paths', () => {
    expect(existsSync(sdkPath)).toBe(true);
    const sdk = readFileSync(sdkPath, 'utf8');
    const urls = extractSdkUrls(sdk);
    expect(urls.length).toBeGreaterThan(0);
    for (const url of urls) {
      expect(url.startsWith(ALLOWED_PUBLIC_PREFIX), url).toBe(true);
      for (const forbidden of FORBIDDEN_API_PATTERNS) {
        expect(url, `${url} matches ${forbidden}`).not.toMatch(forbidden);
      }
    }
  });

  it('checked-in OpenAPI snapshot paths are exclusively public', () => {
    expect(existsSync(openApiPath)).toBe(true);
    const document = JSON.parse(readFileSync(openApiPath, 'utf8')) as {
      paths?: Record<string, unknown>;
    };
    const paths = Object.keys(document.paths ?? {});
    expect(paths.length).toBeGreaterThan(0);
    for (const path of paths) {
      expect(path.startsWith(ALLOWED_PUBLIC_PREFIX) || path.startsWith('/api/v1/public'), path).toBe(
        true,
      );
      for (const forbidden of FORBIDDEN_API_PATTERNS) {
        expect(path, path).not.toMatch(forbidden);
      }
    }
  });

  it('SPA source (excluding generated) never hardcodes non-public API surfaces', () => {
    const files = collectSourceFiles(srcRoot);
    expect(files.length).toBeGreaterThan(20);

    const violations: string[] = [];
    for (const file of files) {
      const content = readFileSync(file, 'utf8');
      // Skip pure documentation comments that only name forbidden surfaces as negatives.
      // Still fail on string/URL literals and import paths that would call them.
      for (const pattern of FORBIDDEN_API_PATTERNS) {
        if (!pattern.test(content)) continue;
        // Allow explicit negative proofs in this boundary pack and privacy tests.
        const rel = relative(spaRoot, file).replaceAll('\\', '/');
        if (
          rel.includes('public-api-boundary.test') ||
          rel.includes('contact-privacy-safety') ||
          rel.includes('pii-cache-log-safety')
        ) {
          continue;
        }
        // Permit comments that forbid the surface (prove-not / never / must not).
        const lines = content.split(/\r?\n/u);
        for (let index = 0; index < lines.length; index += 1) {
          const line = lines[index] ?? '';
          if (!pattern.test(line)) continue;
          const isCommentOnly =
            /^\s*(\/\/|\*|\/\*)/u.test(line) &&
            /(never|forbid|must not|not call|no SPA|boundary|non-public|prohibited)/iu.test(line);
          if (isCommentOnly) continue;
          violations.push(`${rel}:${index + 1}: ${line.trim()}`);
        }
      }
    }

    expect(violations, violations.join('\n')).toEqual([]);
  });

  it('publicApiClient is the sole configured transport base for business APIs', async () => {
    const { publicApiClient } = await import('./public-client');
    const config = publicApiClient.getConfig();
    // Same-origin proxy mode uses empty base; absolute base must not point at management hosts.
    const baseUrl = String(config.baseUrl ?? '');
    expect(baseUrl).not.toMatch(/management|customer-self|provider-webhook/iu);
    expect(baseUrl === '' || baseUrl === '/' || baseUrl.startsWith('http')).toBe(true);
  });
});
