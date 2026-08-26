import { useEffect, useState } from "react";
import { requestLifecycle } from "./client/request-lifecycle";

export interface BoundedPollingOptions {
  readonly key: string;
  readonly enabled: boolean;
  readonly terminal: boolean;
  readonly intervalMs: number;
  readonly maximumAttempts: number;
  readonly poll: (signal: AbortSignal) => void | Promise<void>;
}

/**
 * Sequential polling tied to the global route/scope/logout lifecycle.
 * Hidden tabs cancel the current run; becoming visible starts a fresh bound.
 */
export function useBoundedPolling(options: BoundedPollingOptions): void {
  const [visibilityGeneration, setVisibilityGeneration] = useState(0);
  const { enabled, intervalMs, key, maximumAttempts, poll, terminal } = options;

  useEffect(() => {
    const visibilityChanged = () => {
      setVisibilityGeneration((generation) => generation + 1);
    };
    document.addEventListener("visibilitychange", visibilityChanged);
    return () => {
      document.removeEventListener("visibilitychange", visibilityChanged);
    };
  }, []);

  useEffect(() => {
    if (!enabled || terminal || document.visibilityState !== "visible") {
      return;
    }
    if (
      !Number.isInteger(maximumAttempts) ||
      maximumAttempts < 1 ||
      intervalMs < 1
    ) {
      throw new TypeError("Polling bounds must be positive integers");
    }
    const lifecycleKey = `poll:${key}`;
    const lifecycle = requestLifecycle.begin(lifecycleKey);
    let timer: ReturnType<typeof setTimeout> | null = null;
    let stopped = false;
    let attempt = 0;
    const stop = () => {
      stopped = true;
      if (timer !== null) clearTimeout(timer);
      timer = null;
    };
    const schedule = () => {
      if (
        stopped ||
        lifecycle.signal.aborted ||
        document.visibilityState !== "visible" ||
        attempt >= maximumAttempts
      ) {
        stop();
        return;
      }
      timer = setTimeout(() => {
        attempt += 1;
        void Promise.resolve(poll(lifecycle.signal)).then(
          () => {
            schedule();
          },
          () => {
            stop();
          },
        );
      }, intervalMs);
    };
    const abort = () => {
      stop();
    };
    lifecycle.signal.addEventListener("abort", abort, { once: true });
    schedule();
    return () => {
      lifecycle.signal.removeEventListener("abort", abort);
      stop();
      requestLifecycle.finish(lifecycleKey, lifecycle.generation);
    };
  }, [
    enabled,
    intervalMs,
    key,
    maximumAttempts,
    poll,
    terminal,
    visibilityGeneration,
  ]);
}
