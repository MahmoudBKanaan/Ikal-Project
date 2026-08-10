/**
 * S-021: scenario coverage for validation, consent, scanner outcomes, transport,
 * rate limit, offline, server failure, success, and state clearing.
 */

import {
  cleanUploadFixture,
  interruptedUploadFixture,
  pendingUploadFixture,
  rejectedUploadFixture,
  scannerFailureFixture,
} from '@shared/api/fixtures/upload-flow-fixtures';

import {
  APPLICATION_MARKETING_OPT_IN,
  createEmptyDraft,
  draftHasMarketingConsent,
  FORBIDDEN_APPLICATION_WRITE_KEYS,
  hasBackendApprovedCleanCv,
  mergeDraft,
  toApplicationWriteBody,
} from './application-draft';
import {
  canSubmitApplication,
  toSubmittableApplicationBody,
} from './application-submission';
import {
  beginCvCompletion,
  clearedCvAttachment,
  finishCvCompletion,
  resetCvGrantLifecycleForTests,
} from './cv-grant-lifecycle';
import {
  interpretCvScanReceipt,
  uploadToSignedPrivateDestination,
} from './cv-upload-api';
import { resolveDevScannerScenarioFromFilename } from './dev-scanner-scenarios';

function baseDraft() {
  return mergeDraft(createEmptyDraft('job-1'), {
    applicantName: 'Sara',
    applicantEmail: 'sara@example.test',
    applicantPhone: '+966501234567',
    coverLetter: 'Hello',
  });
}

describe('application flow scenarios (S-019–S-021)', () => {
  beforeEach(() => {
    resetCvGrantLifecycleForTests();
  });

  it('S-019: recruitment consent starts false and is separate from marketing', () => {
    const empty = createEmptyDraft('job-1');
    expect(empty.privacyAcknowledged).toBe(false);
    expect(APPLICATION_MARKETING_OPT_IN).toBe(false);
    expect(draftHasMarketingConsent(empty)).toBe(false);
    const body = toApplicationWriteBody(
      mergeDraft(baseDraft(), {
        privacyAcknowledged: true,
        cvFileId: 'file-1',
        cvScanStatus: 'CLEAN',
        cvAssetStatus: 'ACTIVE',
      }),
    );
    for (const key of FORBIDDEN_APPLICATION_WRITE_KEYS) {
      expect(Object.prototype.hasOwnProperty.call(body, key)).toBe(false);
    }
  });

  it('S-021: consent required blocks submit', () => {
    const withCv = mergeDraft(baseDraft(), {
      cvFileId: 'file-1',
      cvScanStatus: 'CLEAN',
      cvAssetStatus: 'ACTIVE',
      privacyAcknowledged: false,
    });
    expect(canSubmitApplication(withCv)).toEqual({
      ok: false,
      reason: 'missing-recruitment-consent',
    });
  });

  it('S-021: validation — missing personal blocks submit', () => {
    const gate = canSubmitApplication(createEmptyDraft('job-1'));
    expect(gate).toEqual({ ok: false, reason: 'missing-personal' });
  });

  it('S-021: scanner delay (pending) is not usable for submit', () => {
    const scenario = resolveDevScannerScenarioFromFilename('pending-candidate.pdf');
    expect(scenario.usableForApplication).toBe(false);
    const receipt = pendingUploadFixture.body.data;
    const interpretation = interpretCvScanReceipt(receipt);
    expect(interpretation.phase).toBe('scan-pending');
    expect(interpretation.usable).toBe(false);
    const draft = mergeDraft(baseDraft(), {
      cvFileId: receipt.fileId || 'pending-file',
      cvScanStatus: 'PENDING',
      cvAssetStatus: 'PENDING',
      privacyAcknowledged: true,
    });
    expect(hasBackendApprovedCleanCv(draft)).toBe(false);
    expect(toSubmittableApplicationBody(draft)).toBeNull();
  });

  it('S-021: rejected CV is not usable', () => {
    const receipt = rejectedUploadFixture.body.data;
    const interpretation = interpretCvScanReceipt(receipt);
    expect(interpretation.phase).toBe('rejected');
    expect(interpretation.usable).toBe(false);
    expect(
      resolveDevScannerScenarioFromFilename('rejected-candidate.pdf').usableForApplication,
    ).toBe(false);
  });

  it('S-021: scanner failure is not usable', () => {
    const interpretation = interpretCvScanReceipt(scannerFailureFixture.body.data);
    // FAILED + QUARANTINED collapse to non-usable (rejected branch or error).
    expect(interpretation.usable).toBe(false);
    expect(interpretation.phase === 'rejected' || interpretation.phase === 'error').toBe(true);
  });

  it('S-021: interrupted upload is retryable without reusing completion token', async () => {
    expect(interruptedUploadFixture.expected.reuseCompletionToken).toBe(false);
    expect(interruptedUploadFixture.expected.submitApplication).toBe(false);
    const fetchImpl = vi
      .fn()
      .mockRejectedValue(new TypeError(interruptedUploadFixture.transportError.message));
    const result = await uploadToSignedPrivateDestination({
      uploadUrl: 'http://127.0.0.1:10000/obj',
      requiredHeaders: { 'Content-Type': 'application/pdf' },
      body: new Blob(['x']),
      fetchImpl,
    });
    expect(result.ok).toBe(false);
    if (!result.ok) {
      expect(result.failureKind === 'network-error' || result.failureKind === 'network-offline').toBe(
        true,
      );
    }
  });

  it('S-021: retry uses a new completion attempt after failed complete', () => {
    expect(beginCvCompletion('req-retry')).toBe(true);
    finishCvCompletion('req-retry', false);
    expect(beginCvCompletion('req-retry')).toBe(true);
  });

  it('S-021: rate-limit / offline / server failure gate recovery flags', async () => {
    const { planWriteFailureRecovery } = await import('@shared/api/write-policy');
    expect(
      planWriteFailureRecovery({ failureKind: 'rate-limited', retryAfterSeconds: 30 }),
    ).toMatchObject({
      automaticRetry: false,
      showRetryAction: true,
      disableSubmit: true,
    });
    expect(
      planWriteFailureRecovery({ failureKind: 'network-offline', retryAfterSeconds: null }),
    ).toMatchObject({
      automaticRetry: false,
      showRetryAction: true,
    });
    expect(
      planWriteFailureRecovery({ failureKind: 'server-error', retryAfterSeconds: null }),
    ).toMatchObject({
      automaticRetry: false,
      showRetryAction: true,
    });
  });

  it('S-021: success path attaches clean CV and clears state on reset', () => {
    const clean = cleanUploadFixture.body.data;
    const interpretation = interpretCvScanReceipt(clean);
    expect(interpretation.usable).toBe(true);
    const cleanFileId = clean.fileId || 'clean-file';
    const ready = mergeDraft(baseDraft(), {
      cvFileId: cleanFileId,
      cvScanStatus: 'CLEAN',
      cvAssetStatus: 'ACTIVE',
      privacyAcknowledged: true,
      captchaToken: '',
    });
    expect(canSubmitApplication(ready).ok).toBe(true);
    const body = toSubmittableApplicationBody(ready);
    expect(body?.cvFileId).toBe(cleanFileId);

    const cleared = mergeDraft(ready, clearedCvAttachment());
    expect(cleared.cvFileId).toBe('');
    expect(hasBackendApprovedCleanCv(cleared)).toBe(false);
    const empty = createEmptyDraft(ready.jobPostId);
    expect(empty.applicantName).toBe('');
    expect(empty.privacyAcknowledged).toBe(false);
    expect(empty.captchaToken).toBe('');
  });
});
