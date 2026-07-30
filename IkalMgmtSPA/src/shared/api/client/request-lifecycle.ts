type LifecycleReason =
  "route-change" | "scope-change" | "locale-change" | "logout";

interface ActiveRequest {
  readonly controller: AbortController;
  readonly generation: number;
}

export class RequestLifecycle {
  private generation = 0;
  private readonly active = new Map<string, ActiveRequest>();

  begin(key: string): {
    readonly signal: AbortSignal;
    readonly generation: number;
  } {
    this.active
      .get(key)
      ?.controller.abort(new DOMException("Superseded", "AbortError"));
    const controller = new AbortController();
    const request = { controller, generation: ++this.generation };
    this.active.set(key, request);
    return { signal: controller.signal, generation: request.generation };
  }

  isCurrent(key: string, generation: number): boolean {
    const request = this.active.get(key);
    return (
      request?.generation === generation && !request.controller.signal.aborted
    );
  }

  commitIfCurrent<T>(
    key: string,
    generation: number,
    value: T,
    commit: (value: T) => void,
  ): boolean {
    if (!this.isCurrent(key, generation)) {
      return false;
    }
    commit(value);
    return true;
  }

  finish(key: string, generation: number): void {
    if (this.active.get(key)?.generation === generation) {
      this.active.delete(key);
    }
  }

  cancelAll(reason: LifecycleReason): void {
    for (const request of this.active.values()) {
      request.controller.abort(new DOMException(reason, "AbortError"));
    }
    this.active.clear();
    this.generation++;
  }
}

export const requestLifecycle = new RequestLifecycle();

export async function runLatest<T>(
  key: string,
  operation: (signal: AbortSignal) => Promise<T>,
  commit: (value: T) => void,
): Promise<boolean> {
  const request = requestLifecycle.begin(key);
  try {
    const value = await operation(request.signal);
    return requestLifecycle.commitIfCurrent(
      key,
      request.generation,
      value,
      commit,
    );
  } finally {
    requestLifecycle.finish(key, request.generation);
  }
}

export function notifyRouteChange(): void {
  requestLifecycle.cancelAll("route-change");
}
