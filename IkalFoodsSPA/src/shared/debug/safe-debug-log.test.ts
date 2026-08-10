import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs';
import { join, relative, resolve } from 'node:path';

import { sanitizeSafeDebugMeta, safeDebugLog } from './safe-debug-log';

/**
 * Y-013: debug instrumentation must not accept or retain form bodies, CV URLs, tokens, or PII.
 */

const spaRoot = process.cwd();
const srcRoot = resolve(spaRoot, 'src');

const FORBIDDEN_CONSOLE_IN_FEATURES =
  /console\.(log|debug|info|warn|error)\s*\(/u;

function collectSourceFiles(directory: string): string[] {
  const results: string[] = [];
  for (const entry of readdirSync(directory)) {
    const fullPath = join(directory, entry);
    const stats = statSync(fullPath);
    if (stats.isDirectory()) {
      if (entry === 'generated' || entry === 'node_modules') continue;
      results.push(...collectSourceFiles(fullPath));
      continue;
    }
    if (/\.(ts|tsx)$/u.test(entry) && !entry.endsWith('.d.ts') && !entry.endsWith('.test.ts') && !entry.endsWith('.test.tsx')) {
      results.push(fullPath);
    }
  }
  return results;
}

describe('Y-013 safe debug log', () => {
  it('accepts only primitive operational metadata', () => {
    expect(
      sanitizeSafeDebugMeta({
        operationName: 'submit_1',
        status: 201,
        offline: false,
      }),
    ).toEqual({
      operationName: 'submit_1',
      status: 201,
      offline: false,
    });
  });

  it('rejects body / PII / token / signed URL shaped keys and values', () => {
    expect(sanitizeSafeDebugMeta({ messageBody: 'hello' })).toBeNull();
    expect(sanitizeSafeDebugMeta({ applicantEmail: 'a@b.c' })).toBeNull();
    expect(sanitizeSafeDebugMeta({ captchaToken: 'tok' })).toBeNull();
    expect(sanitizeSafeDebugMeta({ uploadUrl: 'https://storage/x' })).toBeNull();
    expect(sanitizeSafeDebugMeta({ signedUrl: 'https://x' })).toBeNull();
    expect(
      sanitizeSafeDebugMeta({
        note: 'see https://minio.example/put?X-Amz-Signature=abc',
      }),
    ).toBeNull();
    expect(sanitizeSafeDebugMeta({ note: 'call +966501234567' })).toBeNull();
    expect(sanitizeSafeDebugMeta({ note: 'user@example.test' })).toBeNull();
    expect(sanitizeSafeDebugMeta({ nested: { a: 1 } })).toBeNull();
  });

  it('safeDebugLog does not throw on unsafe meta (silent no-op path)', () => {
    expect(() =>
      { safeDebugLog('probe', {
        messageBody: 'secret',
        senderEmail: 'sara@example.test',
      }); },
    ).not.toThrow();
    expect(() => { safeDebugLog('ok', { status: 200 }); }).not.toThrow();
  });
});

describe('Y-013 no raw console logging in feature/entity/route production sources', () => {
  it('forbids console.* in src features, entities, routes, and app (use diagnostics / safeDebugLog)', () => {
    expect(existsSync(srcRoot)).toBe(true);
    const roots = ['features', 'entities', 'routes', 'app'].map((name) => resolve(srcRoot, name));
    const violations: string[] = [];

    for (const root of roots) {
      if (!existsSync(root)) continue;
      for (const file of collectSourceFiles(root)) {
        const content = readFileSync(file, 'utf8');
        const lines = content.split(/\r?\n/u);
        lines.forEach((line, index) => {
          if (!FORBIDDEN_CONSOLE_IN_FEATURES.test(line)) return;
          // Allow explicit comments documenting the ban.
          if (/^\s*\/\//u.test(line) || /^\s*\*/u.test(line)) return;
          const rel = relative(spaRoot, file).replaceAll('\\', '/');
          violations.push(`${rel}:${index + 1}: ${line.trim()}`);
        });
      }
    }

    expect(violations, violations.join('\n')).toEqual([]);
  });

  it('documents the safe channels', () => {
    expect(existsSync(resolve(spaRoot, 'src/shared/api/diagnostics.ts'))).toBe(true);
    expect(existsSync(resolve(spaRoot, 'src/shared/debug/safe-debug-log.ts'))).toBe(true);
  });
});
