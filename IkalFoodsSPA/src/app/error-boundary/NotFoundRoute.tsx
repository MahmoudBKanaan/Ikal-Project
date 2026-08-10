import { GenericUnavailable } from '@shared/ui/state/GenericUnavailable';

/**
 * T-015: TanStack Router wildcard notFoundComponent.
 * Same generic unavailable panel as route-specific missing resources.
 */
export function NotFoundRoute() {
  return <GenericUnavailable />;
}
