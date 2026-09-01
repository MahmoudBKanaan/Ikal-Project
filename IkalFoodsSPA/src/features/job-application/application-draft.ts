/**
 * Ephemeral job-application draft (S-004, S-006, S-019).
 * Only fields defined by PublicJobApplicationRequestWritable (+ local recruitment consent UI).
 * Never written to localStorage / sessionStorage / URLs.
 *
 * S-019: recruitment consent is unchecked by default and is not marketing opt-in.
 * Marketing / newsletter fields must never appear on this draft or write body.
 */

import {
  toQuestionAnswerWriteBody,
  type ApplicationQuestionAnswers,
} from './application-questions';

import type { PublicJobApplicationRequestWritable } from '@shared/api/generated/types.gen';

export type ApplicationStepId = 1 | 2 | 3;

/** S-019: local consent is recruitment-only; never marketing. */
export const RECRUITMENT_CONSENT_SCOPE = 'recruitment-only' as const;

/** Explicit non-marketing contract for tests and UI markers. */
export const APPLICATION_MARKETING_OPT_IN = false as const;

export type CvDraftScanStatus = '' | 'PENDING' | 'CLEAN' | 'INFECTED' | 'FAILED';
export type CvDraftAssetStatus = '' | 'PENDING' | 'ACTIVE' | 'QUARANTINED' | 'REJECTED' | 'DELETED';

export type ApplicationDraft = Readonly<{
  jobPostId: string;
  applicantName: string;
  applicantEmail: string;
  applicantPhone: string;
  coverLetter: string;
  questionAnswers: ApplicationQuestionAnswers;
  /** Safe display name only — never signed URLs or completion tokens. */
  cvFileName: string;
  /** Set only when completion receipt is CLEAN (usable). */
  cvFileId: string;
  /** Last backend scan status from completion receipt (S-013). */
  cvScanStatus: CvDraftScanStatus;
  cvAssetStatus: CvDraftAssetStatus;
  /**
   * S-019: recruitment privacy acknowledgement only.
   * Always starts false; never pre-checked; never implies marketing consent.
   */
  privacyAcknowledged: boolean;
  captchaToken: string;
}>;

export function createEmptyDraft(jobPostId: string): ApplicationDraft {
  return Object.freeze({
    jobPostId,
    applicantName: '',
    applicantEmail: '',
    applicantPhone: '',
    coverLetter: '',
    questionAnswers: Object.freeze({}),
    cvFileName: '',
    cvFileId: '',
    cvScanStatus: '',
    cvAssetStatus: '',
    // S-019: recruitment consent unchecked by default
    privacyAcknowledged: false,
    captchaToken: '',
  });
}

/** S-019: draft must not carry marketing consent state. */
export function draftHasMarketingConsent(draft: ApplicationDraft): boolean {
  void draft;
  return APPLICATION_MARKETING_OPT_IN;
}

export function mergeDraft(
  current: ApplicationDraft,
  patch: Partial<ApplicationDraft>,
): ApplicationDraft {
  return Object.freeze({
    ...current,
    ...patch,
    jobPostId: current.jobPostId,
  });
}

/**
 * S-015: a CV may be referenced on submit only when the backend receipt was CLEAN.
 * Pending / infected / failed file ids must never be sent.
 */
export function hasBackendApprovedCleanCv(draft: ApplicationDraft): boolean {
  const fileId = draft.cvFileId.trim();
  if (!fileId) return false;
  if (draft.cvScanStatus !== 'CLEAN') return false;
  // ACTIVE is the normal clean asset status; empty is tolerated only if scan is CLEAN
  // and file id was set from a usable completion receipt.
  if (draft.cvAssetStatus && draft.cvAssetStatus !== 'ACTIVE') return false;
  return true;
}

/**
 * Maps draft to OpenAPI write body (S-004). Omits non-clean cvFileId (S-015).
 * S-019: never emits marketing fields (not on the public application contract).
 */
export function toApplicationWriteBody(
  draft: ApplicationDraft,
): PublicJobApplicationRequestWritable {
  const cleanCv = hasBackendApprovedCleanCv(draft);
  return {
    jobPostId: draft.jobPostId,
    applicantName: draft.applicantName.trim(),
    applicantEmail: draft.applicantEmail.trim(),
    applicantPhone: draft.applicantPhone.trim(),
    coverLetter: draft.coverLetter.trim() || undefined,
    cvFileId: cleanCv ? draft.cvFileId.trim() : undefined,
    captchaToken: draft.captchaToken.trim() || undefined,
    answers: toQuestionAnswerWriteBody(draft.questionAnswers),
  };
}

/** Keys that must never appear on a job-application write body (S-019). */
export const FORBIDDEN_APPLICATION_WRITE_KEYS = [
  'marketingOptIn',
  'marketingConsent',
  'newsletter',
  'promoConsent',
  'subscribe',
] as const;

export const APPLICATION_STEPS = [
  { id: 'personal', step: 1 as const },
  { id: 'details', step: 2 as const },
  { id: 'review', step: 3 as const },
] as const;
