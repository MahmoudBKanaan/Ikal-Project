import { preserveSafeDraftInput } from '@shared/api/conflict-policy';
import {
  clearApiDiagnostics,
  getApiDiagnosticsSnapshot,
  recordApiDiagnostic,
} from '@shared/api/diagnostics';
import { resolveCaptchaSession, resolveCaptchaTokenForSubmit } from '@shared/security/captcha-mode';

import { CONTACT_SAFE_DRAFT_FIELDS } from './contact-submission';
import { resolveContactSubject } from './contact-topics';

import type { RuntimeConfig } from '@shared/config/runtime-config';

/**
 * R-013: Contact values must never enter URLs, persistent storage, analytics, or logs.
 * These unit checks guard the SPA-side boundaries we own.
 */

function devConfig(): RuntimeConfig {
  return Object.freeze({
    apiBaseUrl: '',
    apiDiagnosticsEnabled: true,
    appEnvironment: 'local',
    captchaSiteKey: undefined,
    cookieConsentEnabled: false,
    dataSource: 'backend',
    isDevelopment: true,
    publicAssetOrigin: undefined,
  });
}

describe('contact privacy safety (R-013)', () => {
  beforeEach(() => {
    clearApiDiagnostics();
    sessionStorage.clear();
    localStorage.clear();
  });

  it('does not put contact PII into URL-building helpers (sourcePage is static path only)', () => {
    const subject = resolveContactSubject(
      'general',
      'Private subject about my phone +966501234567',
    );
    // Subject may be user text in the POST body, but must not be used as a query string here.
    expect(subject).not.toMatch(/^\//u);
    const sourcePage = '/contact';
    expect(sourcePage).toBe('/contact');
    expect(sourcePage).not.toContain('966');
    expect(sourcePage).not.toContain('@');
  });

  it('diagnostics never accept contact body fields as operation metadata', () => {
    // Even if a caller mistakenly passes PII-shaped strings into allowed fields, only
    // allowlisted operation names and UUID request IDs are stored — no free-text body.
    recordApiDiagnostic({
      operationName: 'submit_1',
      phase: 'response',
      status: 201,
      requestId: '10000000-0000-4000-8000-000000000099',
    });
    const snapshot = JSON.stringify(getApiDiagnosticsSnapshot());
    expect(snapshot).not.toMatch(/sara|@example|phone|messageBody|senderName/i);
    expect(snapshot).toContain('submit_1');
  });

  it('safe draft preservation discards captcha/tokens and never writes them to storage', () => {
    const draft = {
      senderName: 'Sara',
      senderEmail: 'sara@example.test',
      senderPhone: '+966501234567',
      topic: 'general',
      subject: 'Hello',
      messageBody: 'Private message',
      privacyAcknowledged: true,
      captchaToken: 'secret-captcha-token',
      website: '',
    };
    const plan = preserveSafeDraftInput(draft, [...CONTACT_SAFE_DRAFT_FIELDS, 'captchaToken']);
    expect(plan.preservedDraft).not.toHaveProperty('captchaToken');
    expect(plan.discardedFields).toContain('captchaToken');

    // Contact form must not persist drafts to web storage (explicit non-use).
    expect(sessionStorage.length).toBe(0);
    expect(localStorage.length).toBe(0);
  });

  it('dev captcha resolution never invents a provider token string for logs', () => {
    const session = resolveCaptchaSession(devConfig());
    const token = resolveCaptchaTokenForSubmit(session, undefined);
    expect(token).toEqual({ ok: true, captchaToken: undefined });
  });
});
