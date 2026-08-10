/**
 * T-006: Consent-dependent public writes require a published legal notice.
 * When the required notice is unavailable, local submission must be blocked.
 */

import type { CachedAwarePublicResult } from '@shared/api/cached-query-result';
import type { PublicLegalDocumentResponse } from '@shared/api/generated/types.gen';

export type LegalNoticeAvailability =
  | Readonly<{ status: 'loading' }>
  | Readonly<{ status: 'published'; title?: string; version?: string }>
  | Readonly<{ status: 'unavailable' }>;

/**
 * Interprets a legal-document query result for consent gating.
 * Loading does not unlock consent; only a successful published projection does.
 */
export function resolveLegalNoticeAvailability(
  result: CachedAwarePublicResult<PublicLegalDocumentResponse> | undefined,
  queryState: Readonly<{ isLoading: boolean; isPending: boolean }>,
): LegalNoticeAvailability {
  if (queryState.isLoading || queryState.isPending || result === undefined) {
    return Object.freeze({ status: 'loading' });
  }
  if (result.ok) {
    const title = result.data.title?.trim();
    const body = result.data.body?.trim();
    if (title && body) {
      return Object.freeze({
        status: 'published',
        title,
        version: result.data.version?.trim(),
      });
    }
    return Object.freeze({ status: 'unavailable' });
  }
  return Object.freeze({ status: 'unavailable' });
}

/** Consent may be offered only when the notice is published. */
export function allowsConsentDependentSubmit(
  availability: LegalNoticeAvailability,
): boolean {
  return availability.status === 'published';
}
