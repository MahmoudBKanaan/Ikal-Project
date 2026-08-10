import {
  isGenericUnavailableFailure,
  type PublicFailureKind,
} from '@shared/api/error-mapping';

import type { PublicApiFailure, PublicApiResult } from '@shared/api/public-result';

/**
 * Q-013: one generic unavailable surface for every non-applicable job identity.
 * Closed, unpublished, expired, missing, and guessed IDs must be indistinguishable.
 */

export type JobUnavailablePresentation = Readonly<{
  kind: 'generic-unavailable';
  titleKey: 'routes.unavailable.title';
  descriptionKey: 'routes.unavailable.description';
  /** Careers-scoped recovery navigation. */
  actionHref: '/careers';
  revealCause: false;
  supportRequestId: string | undefined;
  surface: 'job-generic-unavailable';
}>;

/**
 * Failures that must collapse to the same public-safe unavailable UI for jobs.
 * Transport failures stay recoverable (retry/offline).
 */
export function isJobGenericUnavailableKind(kind: PublicFailureKind): boolean {
  if (isGenericUnavailableFailure(kind)) return true;
  // Some backends may map closed/expired as business-rule; still do not reveal cause.
  return kind === 'business-rule' || kind === 'contract-error';
}

export function isJobGenericUnavailableResult(
  result: PublicApiResult<unknown> | undefined,
): boolean {
  if (!result || result.ok) return false;
  return (
    isJobGenericUnavailableKind(result.failureKind) ||
    result.status === 404 ||
    result.status === 403 ||
    result.status === 410
  );
}

/**
 * Builds the single careers-scoped unavailable presentation.
 * Never attaches backend error messages or disposition codes to the UI model.
 */
export function toJobGenericUnavailable(
  failure?: Pick<PublicApiFailure, 'failureKind' | 'status' | 'supportIds' | 'error'> | null,
): JobUnavailablePresentation {
  return Object.freeze({
    kind: 'generic-unavailable' as const,
    titleKey: 'routes.unavailable.title' as const,
    descriptionKey: 'routes.unavailable.description' as const,
    actionHref: '/careers' as const,
    revealCause: false as const,
    supportRequestId: failure?.supportIds.requestId,
    surface: 'job-generic-unavailable' as const,
  });
}

/** Empty / non-UUID-looking ids still resolve to the same surface (guessed IDs). */
export function isGuessedOrEmptyJobId(jobId: string): boolean {
  const trimmed = jobId.trim();
  if (!trimmed) return true;
  const uuid =
    /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu;
  return !uuid.test(trimmed);
}
