import { beforeEach, describe, expect, it } from 'vitest';

import { clearApiDiagnostics, getApiDiagnosticsSnapshot, recordApiDiagnostic } from './diagnostics';

import type { SafeApiDiagnosticInput } from './diagnostics';

describe('safe API diagnostics', () => {
  beforeEach(() => {
    clearApiDiagnostics();
  });

  it('retains only allowlisted operational metadata', () => {
    recordApiDiagnostic({
      operationName: 'getPage',
      phase: 'response',
      requestId: '30000000-0000-4000-8000-000000000001',
      status: 200,
      body: { applicantEmail: 'person@example.test' },
      signedUrl: 'https://storage.example.test/private-token',
    } as SafeApiDiagnosticInput & { body: unknown; signedUrl: string });

    expect(getApiDiagnosticsSnapshot()).toEqual([
      expect.objectContaining({
        operationName: 'getPage',
        phase: 'response',
        requestId: '30000000-0000-4000-8000-000000000001',
        status: 200,
      }),
    ]);
    expect(getApiDiagnosticsSnapshot()[0]).not.toHaveProperty('body');
    expect(getApiDiagnosticsSnapshot()[0]).not.toHaveProperty('signedUrl');
  });

  it('rejects operation names and request IDs that could carry arbitrary values', () => {
    recordApiDiagnostic({
      operationName: 'GET /contact?email=person@example.test',
      phase: 'request',
    });
    recordApiDiagnostic({ operationName: 'getPage', phase: 'request', requestId: 'signed-token' });
    expect(getApiDiagnosticsSnapshot()).toHaveLength(0);
  });
});
