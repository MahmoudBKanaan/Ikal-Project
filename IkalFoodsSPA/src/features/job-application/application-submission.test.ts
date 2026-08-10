import { createEmptyDraft, mergeDraft } from './application-draft';
import {
  canSubmitApplication,
  parseApplicationSubmission,
  toSubmittableApplicationBody,
} from './application-submission';

describe('application-submission (S-015, S-017)', () => {
  const base = mergeDraft(createEmptyDraft('job-1'), {
    applicantName: 'Sara',
    applicantEmail: 'sara@example.test',
    applicantPhone: '+966501234567',
    privacyAcknowledged: true,
    cvFileId: 'cccccccc-cccc-4ccc-8ccc-ccccccccccc1',
    cvScanStatus: 'CLEAN',
    cvAssetStatus: 'ACTIVE',
  });

  it('S-015: allows submit only with backend-approved clean CV', () => {
    expect(canSubmitApplication(base).ok).toBe(true);
    expect(toSubmittableApplicationBody(base)?.cvFileId).toBe(
      'cccccccc-cccc-4ccc-8ccc-ccccccccccc1',
    );

    const pending = mergeDraft(base, { cvScanStatus: 'PENDING', cvFileId: 'x' });
    const pendingGate = canSubmitApplication(pending);
    expect(pendingGate).toEqual({ ok: false, reason: 'missing-clean-cv' });
    expect(toSubmittableApplicationBody(pending)).toBeNull();
  });

  it('S-017: blocks already-submitted gate', () => {
    expect(canSubmitApplication(base, { alreadySubmitted: true })).toEqual({
      ok: false,
      reason: 'already-submitted',
    });
  });

  it('parses submission receipt without applicant PII', () => {
    expect(
      parseApplicationSubmission({
        id: 'app-1',
        jobPostId: 'job-1',
        status: 'SUBMITTED',
        submittedAt: '2026-08-02T12:00:00Z',
      }),
    ).toEqual({
      id: 'app-1',
      jobPostId: 'job-1',
      status: 'SUBMITTED',
      submittedAt: '2026-08-02T12:00:00Z',
    });
  });
});
