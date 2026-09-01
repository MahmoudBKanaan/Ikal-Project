/**
 * Job application write (S-015, S-017).
 * References only backend-approved clean CV file ids.
 */

import { submit } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { runPublicWrite } from '@shared/api/write-policy';
import { getActiveLocale } from '@shared/i18n/locale';

import {
  hasBackendApprovedCleanCv,
  toApplicationWriteBody,
  type ApplicationDraft,
} from './application-draft';
import { missingRequiredQuestionIds, type ApplicationQuestion } from './application-questions';

import type {
  PublicJobApplicationRequestWritable,
  PublicJobApplicationSubmissionResponse,
} from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

export function parseApplicationSubmission(data: unknown): PublicJobApplicationSubmissionResponse {
  if (!isRecord(data)) {
    throw new Error('Application submission receipt must be an object.');
  }
  const statusRaw = asString(data.status);
  const status =
    statusRaw === 'SUBMITTED' ||
    statusRaw === 'UNDER_REVIEW' ||
    statusRaw === 'SHORTLISTED' ||
    statusRaw === 'INTERVIEW' ||
    statusRaw === 'ACCEPTED' ||
    statusRaw === 'REJECTED' ||
    statusRaw === 'WITHDRAWN'
      ? statusRaw
      : undefined;
  return {
    id: asString(data.id),
    jobPostId: asString(data.jobPostId),
    status,
    submittedAt: asString(data.submittedAt),
  };
}

export type ApplicationSubmitGateReason =
  | 'missing-personal'
  | 'missing-clean-cv'
  | 'missing-required-questions'
  | 'missing-recruitment-consent'
  | 'already-submitted';

export type ApplicationSubmitGate =
  Readonly<{ ok: true }> | Readonly<{ ok: false; reason: ApplicationSubmitGateReason }>;

/** S-015 / S-017 / S-019: client gate before calling the write API. */
export function canSubmitApplication(
  draft: ApplicationDraft,
  options: Readonly<{
    alreadySubmitted?: boolean;
    questions?: readonly ApplicationQuestion[];
  }> = {},
): ApplicationSubmitGate {
  if (options.alreadySubmitted) {
    return Object.freeze({ ok: false, reason: 'already-submitted' });
  }
  if (!draft.applicantName.trim() || !draft.applicantEmail.trim() || !draft.applicantPhone.trim()) {
    return Object.freeze({ ok: false, reason: 'missing-personal' });
  }
  if (!hasBackendApprovedCleanCv(draft)) {
    return Object.freeze({ ok: false, reason: 'missing-clean-cv' });
  }
  if (missingRequiredQuestionIds(options.questions ?? [], draft.questionAnswers).length > 0) {
    return Object.freeze({ ok: false, reason: 'missing-required-questions' });
  }
  // S-019: recruitment consent required; never auto-satisfied.
  if (!draft.privacyAcknowledged) {
    return Object.freeze({ ok: false, reason: 'missing-recruitment-consent' });
  }
  return Object.freeze({ ok: true });
}

/**
 * Builds write body only when a clean CV is present (S-015).
 * Never attaches non-clean file ids.
 */
export function toSubmittableApplicationBody(
  draft: ApplicationDraft,
): PublicJobApplicationRequestWritable | null {
  if (!hasBackendApprovedCleanCv(draft)) return null;
  const body = toApplicationWriteBody(draft);
  if (!body.cvFileId?.trim()) return null;
  return body;
}

/**
 * S-017: single-flight public write via runPublicWrite (no auto-retry, coalesced).
 */
export async function submitJobApplication(
  body: PublicJobApplicationRequestWritable,
): Promise<PublicApiResult<PublicJobApplicationSubmissionResponse>> {
  return runPublicWrite({
    operationKey: 'job-application.submit',
    invoke: async () => {
      const raw = await submit({
        client: publicApiClient,
        body,
      });
      return interpretPublicClientResult(raw, parseApplicationSubmission, {
        requestedLocale: getActiveLocale(),
      });
    },
  });
}
