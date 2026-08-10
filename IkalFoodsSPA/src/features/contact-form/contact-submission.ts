import { submit1 } from '@shared/api/generated/sdk.gen';
import { publicApiClient } from '@shared/api/public-client';
import { interpretPublicClientResult } from '@shared/api/public-result';
import { runPublicWrite } from '@shared/api/write-policy';
import { getActiveLocale } from '@shared/i18n/locale';

import type {
  PublicContactMessageRequestWritable,
  PublicContactMessageSubmissionResponse,
} from '@shared/api/generated/types.gen';
import type { PublicApiResult } from '@shared/api/public-result';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

export function parseContactSubmission(data: unknown): PublicContactMessageSubmissionResponse {
  if (!isRecord(data)) {
    throw new Error('Contact submission receipt must be an object.');
  }
  const statusRaw = asString(data.status);
  const status =
    statusRaw === 'NEW' ||
    statusRaw === 'IN_REVIEW' ||
    statusRaw === 'RESOLVED' ||
    statusRaw === 'SPAM'
      ? statusRaw
      : undefined;
  return {
    id: asString(data.id),
    status,
    submittedAt: asString(data.submittedAt),
  };
}

/**
 * R-009: real local contact write via OpenAPI `submit_1`.
 * R-010: no automatic retries — `runPublicWrite` coalesces and never replays.
 */
export async function submitContactMessage(
  body: PublicContactMessageRequestWritable,
): Promise<PublicApiResult<PublicContactMessageSubmissionResponse>> {
  return runPublicWrite({
    operationKey: 'contact.submit',
    invoke: async () => {
      const raw = await submit1({
        client: publicApiClient,
        body,
      });
      return interpretPublicClientResult(raw, parseContactSubmission, {
        requestedLocale: getActiveLocale(),
      });
    },
  });
}

/** Safe draft allowlist after recoverable failures (R-011). CAPTCHA always discarded. */
export const CONTACT_SAFE_DRAFT_FIELDS = [
  'senderName',
  'senderEmail',
  'senderPhone',
  'topic',
  'subject',
  'messageBody',
  'privacyAcknowledged',
] as const;
