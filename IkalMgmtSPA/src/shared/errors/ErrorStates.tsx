import type { TransportFailureState } from "@shared/api/client/transport-state";
import { getFailurePresentation } from "@shared/errors/failure-presentation";

interface ErrorStateProps {
  readonly failure: TransportFailureState;
  readonly onRetry?: () => void;
  readonly mutation?: boolean;
}

function ErrorState({ failure, onRetry, mutation = false }: ErrorStateProps) {
  const view = getFailurePresentation(failure);
  if (view.silent) return null;
  const canRetry = !mutation && view.retryAllowed && onRetry;
  return (
    <div aria-live="assertive" role="alert">
      <h2>{view.title}</h2>
      <p>{view.message}</p>
      {failure.retryAt ? <p>Retry after: {failure.retryAt}</p> : null}
      {failure.supportIds.requestId ? (
        <p>Request reference: {failure.supportIds.requestId}</p>
      ) : null}
      {failure.supportIds.correlationId ? (
        <p>Correlation reference: {failure.supportIds.correlationId}</p>
      ) : null}
      {canRetry ? <button onClick={onRetry}>Try again</button> : null}
    </div>
  );
}

export function QueryErrorState(props: ErrorStateProps) {
  return <ErrorState {...props} />;
}

export function MutationErrorState(props: ErrorStateProps) {
  return <ErrorState {...props} mutation />;
}
