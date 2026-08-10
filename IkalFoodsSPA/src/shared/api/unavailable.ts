import {
  isGenericUnavailableFailure,
  type PublicFailureKind,
} from './error-mapping';

import type { PublicApiFailure } from './public-result';

/**
 * Generic public unavailable presentation (L-007).
 * Missing, closed, unpublished, inactive, and concealed resources share one surface.
 * Never reveals which condition occurred.
 */
export type GenericUnavailablePresentation = Readonly<{
  kind: 'generic-unavailable';
  /** Route copy key — not a backend cause string. */
  titleKey: 'routes.unavailable.title';
  descriptionKey: 'routes.unavailable.description';
  actionKey: 'routes.unavailable.action';
  actionHref: '/';
  /** Always false: UI must not branch on draft/closed/unpublished/auth cause. */
  revealCause: false;
  supportRequestId: string | undefined;
}>;

export function isGenericUnavailableStatus(status: number | null): boolean {
  return status === 404;
}

export function isGenericUnavailableKind(kind: PublicFailureKind): boolean {
  return isGenericUnavailableFailure(kind);
}

/**
 * Builds a cause-safe unavailable model from a public API failure.
 * Returns null when the failure is not an unavailable-class outcome.
 */
export function toGenericUnavailable(
  failure: Pick<PublicApiFailure, 'failureKind' | 'status' | 'supportIds' | 'error'>,
): GenericUnavailablePresentation | null {
  if (!isGenericUnavailableKind(failure.failureKind) && !isGenericUnavailableStatus(failure.status)) {
    return null;
  }

  return Object.freeze({
    kind: 'generic-unavailable',
    titleKey: 'routes.unavailable.title',
    descriptionKey: 'routes.unavailable.description',
    actionKey: 'routes.unavailable.action',
    actionHref: '/',
    revealCause: false,
    supportRequestId: failure.supportIds.requestId,
  });
}

/**
 * Sanitizes any caller-supplied reason so UI never prints backend disposition text.
 */
export function sanitizeUnavailableReason(reason: unknown): null {
  void reason;
  return null;
}
