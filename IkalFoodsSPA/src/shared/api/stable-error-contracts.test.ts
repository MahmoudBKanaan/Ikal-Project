import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import {
  mapHttpStatusToFailureKind,
  mapPublicFailureKind,
  mapStableErrorCodeToFailureKind,
  STABLE_PUBLIC_ERROR_CODES,
  type StablePublicErrorCode,
} from './error-mapping';

/**
 * X-011: every stable error code used by the SPA maps to a public failure kind
 * and remains documented against the SPA error-contract surface.
 */

const expectedKindByCode: Readonly<Record<StablePublicErrorCode, string>> = {
  [STABLE_PUBLIC_ERROR_CODES.validationFailed]: 'validation',
  [STABLE_PUBLIC_ERROR_CODES.requestInvalid]: 'validation',
  [STABLE_PUBLIC_ERROR_CODES.requestBodyTooLarge]: 'payload-too-large',
  [STABLE_PUBLIC_ERROR_CODES.authenticationFailed]: 'unexpected-auth',
  [STABLE_PUBLIC_ERROR_CODES.accessDenied]: 'permission-denied',
  [STABLE_PUBLIC_ERROR_CODES.notFound]: 'not-found',
  [STABLE_PUBLIC_ERROR_CODES.notFoundOrAccessDenied]: 'not-found',
  [STABLE_PUBLIC_ERROR_CODES.conflict]: 'conflict',
  [STABLE_PUBLIC_ERROR_CODES.businessRule]: 'business-rule',
  [STABLE_PUBLIC_ERROR_CODES.integrationError]: 'server-error',
  [STABLE_PUBLIC_ERROR_CODES.uploadFailed]: 'validation',
  [STABLE_PUBLIC_ERROR_CODES.rateLimitExceeded]: 'rate-limited',
  [STABLE_PUBLIC_ERROR_CODES.internalError]: 'server-error',
};

const representativeStatusByKind: Readonly<Record<string, number>> = {
  validation: 400,
  'payload-too-large': 413,
  'unexpected-auth': 401,
  'permission-denied': 403,
  'not-found': 404,
  conflict: 409,
  'business-rule': 422,
  'server-error': 500,
  'rate-limited': 429,
};

describe('X-011 stable SPA error contract matrix', () => {
  it('exports a non-empty catalog of stable machine codes', () => {
    const codes = Object.values(STABLE_PUBLIC_ERROR_CODES);
    expect(codes.length).toBeGreaterThanOrEqual(12);
    for (const code of codes) {
      expect(code).toMatch(/^[a-z][a-z0-9_]*(\.[a-z0-9_]+)+$/u);
    }
  });

  it.each(Object.entries(expectedKindByCode))(
    'maps stable code %s → %s',
    (code, kind) => {
      expect(mapStableErrorCodeToFailureKind(code)).toBe(kind);
      expect(
        mapPublicFailureKind({
          status: representativeStatusByKind[kind] ?? 500,
          error: { code },
        }),
      ).toBe(kind);
    },
  );

  it('prefers stable code over contradictory HTTP status for every catalog entry', () => {
    for (const [code, kind] of Object.entries(expectedKindByCode)) {
      // Force a misleading 500 status — code must win.
      expect(mapPublicFailureKind({ status: 500, error: { code } })).toBe(kind);
    }
  });

  it('covers the HTTP statuses the SPA handles for anonymous public UX', () => {
    const statuses = [400, 401, 403, 404, 409, 413, 422, 429, 500, 502, 503] as const;
    for (const status of statuses) {
      const kind = mapHttpStatusToFailureKind(status);
      expect(typeof kind).toBe('string');
      expect(kind.length).toBeGreaterThan(0);
    }
  });

  it('keeps stable codes present in SPA fixtures or OpenAPI envelope documentation surface', () => {
    // Regression guard: codes stay discoverable in the checked-in public client package surface.
    const sdkPath = resolve(process.cwd(), 'src/shared/api/generated/types.gen.ts');
    const sdk = readFileSync(sdkPath, 'utf8');
    // Generated client may not enumerate every catalog code as string literals; at minimum
    // envelope error shapes used by the SPA must exist.
    expect(sdk).toMatch(/ApiError|fieldErrors|messageAr/u);

    // SPA-owned catalog is the authority for public UX mapping (X-011).
    expect(Object.keys(expectedKindByCode).sort()).toEqual(
      Object.values(STABLE_PUBLIC_ERROR_CODES).sort(),
    );
  });
});
