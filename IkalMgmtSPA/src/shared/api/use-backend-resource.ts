import { useEffect, useEffectEvent, useState } from "react";
import { runtimeFailureKind, type RuntimeFailureKind } from "./runtime-failure";
import { useBackendRefresh } from "./use-backend-refresh";

export type BackendResourceState<T> =
  | { readonly kind: "loading" }
  | { readonly kind: RuntimeFailureKind }
  | { readonly kind: "success"; readonly value: T };

export function useBackendResource<T>(
  key: string,
  load: (signal: AbortSignal) => Promise<T>,
  onSuccess?: (value: T) => void,
): BackendResourceState<T> {
  const loadResource = useEffectEvent(load);
  const publishSuccess = useEffectEvent((value: T) => {
    onSuccess?.(value);
  });
  const refreshGeneration = useBackendRefresh(undefined, undefined, key);
  const [result, setResult] = useState<{
    readonly key: string;
    readonly state: BackendResourceState<T>;
  }>({ key, state: { kind: "loading" } });

  useEffect(() => {
    const controller = new AbortController();
    void loadResource(controller.signal)
      .then((value) => {
        if (!controller.signal.aborted) {
          publishSuccess(value);
          setResult({ key, state: { kind: "success", value } });
        }
      })
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          setResult({ key, state: { kind: runtimeFailureKind(error) } });
        }
      });
    return () => {
      controller.abort();
    };
  }, [key, refreshGeneration]);

  return result.key === key ? result.state : { kind: "loading" };
}
