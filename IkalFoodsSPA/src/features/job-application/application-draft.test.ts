import {
  APPLICATION_MARKETING_OPT_IN,
  createEmptyDraft,
  draftHasMarketingConsent,
  hasBackendApprovedCleanCv,
  mergeDraft,
  RECRUITMENT_CONSENT_SCOPE,
  toApplicationWriteBody,
} from './application-draft';

describe('application draft (S-004, S-006, S-015, S-019)', () => {
  it('creates an empty in-memory draft for a job post id only', () => {
    const draft = createEmptyDraft('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1');
    expect(draft.jobPostId).toBe('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1');
    expect(draft.applicantName).toBe('');
    expect(draft.privacyAcknowledged).toBe(false);
    expect(RECRUITMENT_CONSENT_SCOPE).toBe('recruitment-only');
    expect(APPLICATION_MARKETING_OPT_IN).toBe(false);
    expect(draftHasMarketingConsent(draft)).toBe(false);
  });

  it('maps only OpenAPI write fields and omits non-clean cvFileId', () => {
    const dirty = mergeDraft(createEmptyDraft('job-1'), {
      applicantName: 'Sara',
      applicantEmail: 'sara@example.test',
      applicantPhone: '+966501234567',
      coverLetter: 'Hello',
      cvFileId: 'file-pending',
      cvScanStatus: 'PENDING',
      captchaToken: 'tok',
    });
    expect(toApplicationWriteBody(dirty).cvFileId).toBeUndefined();
    expect(hasBackendApprovedCleanCv(dirty)).toBe(false);

    const clean = mergeDraft(dirty, {
      cvFileId: 'file-1',
      cvScanStatus: 'CLEAN',
      cvAssetStatus: 'ACTIVE',
    });
    expect(hasBackendApprovedCleanCv(clean)).toBe(true);
    expect(toApplicationWriteBody(clean)).toEqual({
      jobPostId: 'job-1',
      applicantName: 'Sara',
      applicantEmail: 'sara@example.test',
      applicantPhone: '+966501234567',
      coverLetter: 'Hello',
      cvFileId: 'file-1',
      captchaToken: 'tok',
      answers: [],
    });
  });

  it('does not touch web storage when drafting', () => {
    sessionStorage.clear();
    localStorage.clear();
    mergeDraft(createEmptyDraft('job-1'), { applicantName: 'Sara' });
    expect(sessionStorage.length).toBe(0);
    expect(localStorage.length).toBe(0);
  });
});
