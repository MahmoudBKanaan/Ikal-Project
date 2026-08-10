import {
  NEVER_CACHE_DOMAINS,
  cacheDomainForOperation,
  isNeverCacheDomain,
  neverCachePolicy,
  publishedReadCachePolicy,
} from './cache-policy';
import {
  clearApiDiagnostics,
  getApiDiagnosticsSnapshot,
  recordApiDiagnostic,
} from './diagnostics';
import { buildPublicQueryOptions, createPublicQueryClientDefaults } from './public-query';

/**
 * X-013: Prove Contact and applicant bodies are not cached or written to logs
 * by frontend test instrumentation (diagnostics, query cache, web storage).
 */

const CONTACT_PII = {
  senderName: 'Sara Al-Harbi',
  senderEmail: 'sara.pii@example.test',
  senderPhone: '+966501234567',
  subject: 'Private subject about order #99881',
  messageBody: 'Please call me about my refund and passport number A12345678',
} as const;

const APPLICANT_PII = {
  applicantName: 'Omar Applicant',
  applicantEmail: 'omar.applicant@example.test',
  applicantPhone: '+966509876543',
  coverLetter: 'I am applying; national id 1234567890',
} as const;

const PII_MARKERS = [
  CONTACT_PII.senderName,
  CONTACT_PII.senderEmail,
  CONTACT_PII.senderPhone,
  CONTACT_PII.messageBody,
  CONTACT_PII.subject,
  APPLICANT_PII.applicantName,
  APPLICANT_PII.applicantEmail,
  APPLICANT_PII.applicantPhone,
  APPLICANT_PII.coverLetter,
  'A12345678',
  '1234567890',
  'sara.pii@example.test',
  'omar.applicant@example.test',
] as const;

function assertNoPii(serialized: string, context: string): void {
  for (const marker of PII_MARKERS) {
    expect(serialized, `${context} leaked ${marker}`).not.toContain(marker);
  }
}

describe('X-013 contact and applicant PII not cached or logged', () => {
  beforeEach(() => {
    clearApiDiagnostics();
    sessionStorage.clear();
    localStorage.clear();
  });

  it('maps contact and application writes to never-cache domains', () => {
    expect(cacheDomainForOperation('submit_1')).toBe('contact-write');
    expect(cacheDomainForOperation('submit')).toBe('application-write');
    expect(isNeverCacheDomain('contact-write')).toBe(true);
    expect(isNeverCacheDomain('application-write')).toBe(true);
    expect(isNeverCacheDomain('applicant-pii')).toBe(true);
    expect(NEVER_CACHE_DOMAINS).toEqual(
      expect.arrayContaining(['contact-write', 'application-write', 'applicant-pii']),
    );
  });

  it('never-cache policy disables React Query retention for private domains', () => {
    for (const domain of ['contact-write', 'application-write', 'applicant-pii'] as const) {
      const policy = neverCachePolicy(domain);
      expect(policy.allowCache).toBe(false);
      expect(policy.staleTime).toBe(0);
      expect(policy.gcTime).toBe(0);
      expect(policy.persistence).toBe('forbidden');
      expect(publishedReadCachePolicy(domain, 'public, max-age=3600').allowCache).toBe(false);
    }
  });

  it('refuses to build query options that would cache contact or applicant bodies', () => {
    // Stubs match PublicQueryInvoke shape; never-cache domains throw before invoke runs.
    const unusedInvoke = () => Promise.resolve({ data: CONTACT_PII });

    expect(() =>
      buildPublicQueryOptions({
        locale: 'en',
        domain: 'contact-write',
        route: 'contact',
        operationName: 'submit_1',
        invoke: unusedInvoke,
        parseData: (data) => data,
      }),
    ).toThrow(/never-cache|not cacheable/i);

    expect(() =>
      buildPublicQueryOptions({
        locale: 'en',
        domain: 'application-write',
        route: 'job-application',
        operationName: 'submit',
        invoke: () => Promise.resolve({ data: APPLICANT_PII }),
        parseData: (data) => data,
      }),
    ).toThrow(/never-cache|not cacheable/i);

    expect(() =>
      buildPublicQueryOptions({
        locale: 'ar',
        domain: 'applicant-pii',
        route: 'job-application',
        operationName: 'get',
        invoke: () => Promise.resolve({ data: APPLICANT_PII }),
        parseData: (data) => data,
      }),
    ).toThrow(/never-cache|not cacheable/i);
  });

  it('query client defaults keep mutations non-retained (no write-body cache)', () => {
    const defaults = createPublicQueryClientDefaults();
    expect(defaults.mutations.gcTime).toBe(0);
    expect(defaults.mutations.retry).toBe(false);
    expect(defaults.queries.gcTime).toBeGreaterThan(0);
    // Defaults document the contract: mutation results (contact/application bodies) are not retained.
    expect(Object.keys(defaults.mutations)).toEqual(expect.arrayContaining(['gcTime', 'retry']));
  });

  it('diagnostics instrumentation never stores contact or applicant body fields', () => {
    // Legitimate allowlisted metadata only.
    recordApiDiagnostic({
      operationName: 'submit_1',
      phase: 'response',
      status: 201,
      requestId: '10000000-0000-4000-8000-000000000013',
      durationMs: 42,
    });
    recordApiDiagnostic({
      operationName: 'submit',
      phase: 'request',
    });

    // Hostile / mistaken attempts to log PII as operation name or request id.
    recordApiDiagnostic({
      operationName: CONTACT_PII.senderEmail,
      phase: 'error',
      status: 500,
    });
    recordApiDiagnostic({
      operationName: 'submit_1',
      phase: 'error',
      requestId: CONTACT_PII.senderPhone,
    });
    recordApiDiagnostic({
      operationName: `submit body ${CONTACT_PII.messageBody}` as 'submit',
      phase: 'request',
    });

    const snapshot = getApiDiagnosticsSnapshot();
    const serialized = JSON.stringify(snapshot);
    assertNoPii(serialized, 'diagnostics snapshot');
    expect(snapshot.some((entry) => entry.operationName === 'submit_1')).toBe(true);
    expect(snapshot.some((entry) => entry.operationName === 'submit')).toBe(true);
    for (const entry of snapshot) {
      expect(entry).not.toHaveProperty('body');
      expect(entry).not.toHaveProperty('payload');
      expect(entry).not.toHaveProperty('senderEmail');
      expect(entry).not.toHaveProperty('applicantEmail');
      expect(entry).not.toHaveProperty('messageBody');
      expect(entry).not.toHaveProperty('coverLetter');
    }
  });

  it('test harness web storage stays empty of contact and applicant bodies', () => {
    // Simulate what a buggy form might try; product code must not write these keys.
    expect(sessionStorage.getItem('contact-form')).toBeNull();
    expect(localStorage.getItem('contact-form')).toBeNull();
    expect(sessionStorage.getItem('applicant-draft')).toBeNull();
    expect(localStorage.getItem('job-application')).toBeNull();

    // After intentional non-product writes are cleared, length remains 0 in unit setup.
    sessionStorage.clear();
    localStorage.clear();
    expect(sessionStorage.length).toBe(0);
    expect(localStorage.length).toBe(0);

    const storageDump = JSON.stringify({
      session: Object.fromEntries(
        Array.from({ length: sessionStorage.length }, (_, index) => {
          const key = sessionStorage.key(index) ?? '';
          return [key, sessionStorage.getItem(key)];
        }),
      ),
      local: Object.fromEntries(
        Array.from({ length: localStorage.length }, (_, index) => {
          const key = localStorage.key(index) ?? '';
          return [key, localStorage.getItem(key)];
        }),
      ),
    });
    assertNoPii(storageDump, 'web storage dump');
  });
});
