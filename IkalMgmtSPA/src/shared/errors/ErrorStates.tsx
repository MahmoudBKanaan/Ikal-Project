import type { TransportFailureState } from "@shared/api/client/transport-state";
import { getFailurePresentation } from "@shared/errors/failure-presentation";
import { SupportReferences } from "./SupportReferences";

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
      <SupportReferences ids={failure.supportIds} />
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
