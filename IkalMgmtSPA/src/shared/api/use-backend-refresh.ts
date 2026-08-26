import { useCallback, useState } from "react";
import { useBoundedPolling } from "./use-bounded-polling";

export const BACKEND_REFRESH_INTERVAL_MS = 15_000;

/**
 * Produces a new generation for visible, backend-backed screens. Polling is
 * suspended while the document is hidden and starts a fresh bounded run when
 * visibility or the resource key changes.
 */
export function useBackendRefresh(
  intervalMs = BACKEND_REFRESH_INTERVAL_MS,
  maximumAttempts = 120,
  resourceKey = "shared",
): number {
  const [generation, setGeneration] = useState(0);
  const poll = useCallback(() => {
    setGeneration((current) => current + 1);
  }, []);
  useBoundedPolling({
    key: `backend-refresh:${resourceKey}`,
    enabled: true,
    terminal: false,
    intervalMs,
    maximumAttempts,
    poll,
  });

  return generation;
}
