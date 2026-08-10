import { useEffect, useState } from "react";

export const BACKEND_REFRESH_INTERVAL_MS = 15_000;

/**
 * Produces a new generation for visible, backend-backed screens. Polling is
 * suspended while the document is hidden and resumes immediately on focus,
 * visibility restoration, or network reconnection.
 */
export function useBackendRefresh(
  intervalMs = BACKEND_REFRESH_INTERVAL_MS,
): number {
  const [generation, setGeneration] = useState(0);

  useEffect(() => {
    let timer: ReturnType<typeof setInterval> | null = null;
    const refresh = () => {
      if (document.visibilityState === "visible") {
        setGeneration((current) => current + 1);
      }
    };
    const stop = () => {
      if (timer !== null) clearInterval(timer);
      timer = null;
    };
    const start = () => {
      stop();
      if (document.visibilityState === "visible") {
        timer = setInterval(refresh, intervalMs);
      }
    };
    const visibilityChanged = () => {
      if (document.visibilityState === "visible") refresh();
      start();
    };

    start();
    document.addEventListener("visibilitychange", visibilityChanged);
    window.addEventListener("focus", refresh);
    window.addEventListener("online", refresh);
    return () => {
      stop();
      document.removeEventListener("visibilitychange", visibilityChanged);
      window.removeEventListener("focus", refresh);
      window.removeEventListener("online", refresh);
    };
  }, [intervalMs]);

  return generation;
}
