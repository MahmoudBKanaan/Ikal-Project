import { existsSync, readFileSync } from 'node:fs';
import { resolve } from 'node:path';

/**
 * X-010: generated client remains aligned with the checked-in OpenAPI snapshot.
 * Full byte-for-byte regeneration is enforced by `npm run api:check-generated`.
 * This unit pack guards presence + compile surface for local CI without shelling out.
 */

const spaRoot = process.cwd();
const openApiPath = resolve(spaRoot, 'contracts/openapi/ikal-public-api-v1.json');
const generatedDir = resolve(spaRoot, 'src/shared/api/generated');
const requiredGenerated = [
  'index.ts',
  'sdk.gen.ts',
  'types.gen.ts',
  'client.gen.ts',
  'client/index.ts',
] as const;

describe('X-010 generated client vs OpenAPI snapshot', () => {
  it('keeps the OpenAPI snapshot and generated client on disk', () => {
    expect(existsSync(openApiPath)).toBe(true);
    expect(existsSync(generatedDir)).toBe(true);
    for (const relative of requiredGenerated) {
      expect(existsSync(resolve(generatedDir, relative)), relative).toBe(true);
    }
  });

  it('OpenAPI snapshot declares the public API group path', () => {
    const document = JSON.parse(readFileSync(openApiPath, 'utf8')) as {
      openapi?: string;
      paths?: Record<string, unknown>;
      info?: { title?: string };
    };
    expect(document.openapi).toMatch(/^3\./u);
    expect(document.paths).toBeTruthy();
    const paths = Object.keys(document.paths ?? {});
    expect(paths.some((path) => path.includes('/api/v1/public'))).toBe(true);
  });

  it('generated SDK exports the public operations the SPA relies on', async () => {
    const sdk = await import('./generated/sdk.gen');
    // Core public operations used by routes/forms (names from openapi-ts generation).
    // openapi-ts renames operationId submit_1 → submit1 for a valid JS identifier.
    for (const name of [
      'getPage',
      'listBrands',
      'getBrand',
      'list',
      'list1',
      'get',
      'getLegalDocument',
      'submit1',
      'submit',
      'create',
      'complete',
    ] as const) {
      expect(typeof (sdk as Record<string, unknown>)[name], name).toBe('function');
    }
  });

  it('keeps the generated careers list operation bound to the jobs endpoint', async () => {
    const { list1 } = await import('./generated/sdk.gen');
    const get = vi.fn(() => Promise.resolve({}));

    void list1({ client: { get } as never });

    expect(get).toHaveBeenCalledWith(expect.objectContaining({ url: '/api/v1/public/jobs' }));
  });

  it('documents how to fully recompile the client against the snapshot', () => {
    // Operators must run the PowerShell check for hash equality (full X-010 gate).
    expect(existsSync(resolve(spaRoot, 'scripts/contracts/Test-GeneratedClientCurrent.ps1'))).toBe(
      true,
    );
  });
});
