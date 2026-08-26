import { environment } from "@shared/config/environment";
import type { ApiLocale, ApiSuccess } from "@shared/api/contracts/api-response";

import { HttpTransport, type RetryMode } from "./transport";
import { browserSessionStrategy } from "./session-strategy";
import { transportFetch } from "./fetch-bridge";
import { HttpTransportError, statusToFailureKind } from "./transport-state";
import { supportIdsFromResponse } from "./support-reference";

const defaultTransport = new HttpTransport({
  baseUrl: environment.apiBaseUrl,
  session: browserSessionStrategy,
});

const inFlightMutations = new Map<string, Promise<ApiSuccess<unknown>>>();
const activeRequestControllers = new Set<AbortController>();

export function cancelActiveApiRequests(
  reason: "scope-change" | "access-change",
): void {
  for (const controller of activeRequestControllers) {
    controller.abort(new DOMException(reason, "AbortError"));
  }
  activeRequestControllers.clear();
  inFlightMutations.clear();
}

export interface ApiRequestOptions<T> {
  readonly operationKey: string;
  readonly path: `/${string}`;
  readonly locale: ApiLocale;
  readonly parseData: (data: unknown) => T;
  readonly method?: string;
  readonly headers?: HeadersInit;
  readonly body?: BodyInit | null;
  readonly signal?: AbortSignal;
  readonly timeoutMs?: number;
  readonly retryMode?: RetryMode;
  readonly idempotencyKey?: string;
  readonly correlationId?: string;
}

export type MutationReplayProtection =
  | { readonly kind: "idempotency-key"; readonly value: string }
  | { readonly kind: "single-use-token"; readonly value: string };

export interface DangerousMutationOptions<T> extends Omit<
  ApiRequestOptions<T>,
  "idempotencyKey" | "retryMode" | "headers"
> {
  readonly replayProtection: MutationReplayProtection;
  readonly headers?: HeadersInit;
}

export function apiRequest<T>(
  options: ApiRequestOptions<T>,
): Promise<ApiSuccess<T>> {
  const method = (options.method ?? "GET").toUpperCase();
  const controller = new AbortController();
  activeRequestControllers.add(controller);
  const signal =
    options.signal === undefined
      ? controller.signal
      : AbortSignal.any([options.signal, controller.signal]);
  const requestOptions = { ...options, signal };
  if (["GET", "HEAD", "OPTIONS"].includes(method)) {
    const request = defaultTransport.request(requestOptions);
    const cleanupRead = () => activeRequestControllers.delete(controller);
    void request.then(cleanupRead, cleanupRead);
    return request;
  }

  const key = `${method}:${options.operationKey}:${options.path}`;
  const existing = inFlightMutations.get(key);
  if (existing !== undefined) {
    activeRequestControllers.delete(controller);
    return existing as Promise<ApiSuccess<T>>;
  }

  // Management mutations never retry automatically. Repeating an operation is
  // always an explicit user decision after the latest backend state is loaded.
  const request = defaultTransport.request({
    ...requestOptions,
    retryMode: "none",
  });
  inFlightMutations.set(key, request);
  const cleanup = () => {
    if (inFlightMutations.get(key) === request) inFlightMutations.delete(key);
    activeRequestControllers.delete(controller);
  };
  void request.then(cleanup, cleanup);
  return request;
}

/**
 * Executes a replay-sensitive mutation with an explicit backend replay guard.
 * It deliberately retains retryMode=none: a key/token prevents duplicates but
 * does not turn an uncertain mutation into an automatic client retry.
 */
export function dangerousApiMutation<T>(
  options: DangerousMutationOptions<T>,
): Promise<ApiSuccess<T>> {
  const value = options.replayProtection.value.trim();
  if (value.length === 0) {
    throw new TypeError("Mutation replay protection must not be empty");
  }
  const headers = new Headers(options.headers);
  if (options.replayProtection.kind === "single-use-token") {
    headers.set("X-Single-Use-Token", value);
  }
  const { replayProtection, ...request } = options;
  return apiRequest({
    ...request,
    headers,
    retryMode: "none",
    ...(replayProtection.kind === "idempotency-key"
      ? { idempotencyKey: value }
      : {}),
  });
}

export async function apiFileRequest(options: {
  readonly operationKey: string;
  readonly path: `/${string}`;
  readonly locale: ApiLocale;
  readonly signal?: AbortSignal;
  readonly correlationId?: string;
}): Promise<Blob> {
  const controller = new AbortController();
  activeRequestControllers.add(controller);
  const signal =
    options.signal === undefined
      ? controller.signal
      : AbortSignal.any([options.signal, controller.signal]);
  const requestId = crypto.randomUUID();
  const correlationId = options.correlationId ?? crypto.randomUUID();
  const headers = new Headers({
    Accept: "application/octet-stream, text/csv",
    "Accept-Language": options.locale,
    "X-Request-Id": requestId,
    "X-Correlation-Id": correlationId,
  });
  try {
    await browserSessionStrategy.authorize(headers, "GET");
    const response = await transportFetch(
      undefined,
      new URL(options.path.replace(/^\//u, ""), environment.apiBaseUrl),
      {
        method: "GET",
        headers,
        credentials: browserSessionStrategy.credentials,
        signal,
      },
    );
    if (!response.ok) {
      throw new HttpTransportError({
        kind: statusToFailureKind(response.status),
        status: response.status,
        retryAt: null,
        apiError: null,
        meta: null,
        supportIds: supportIdsFromResponse(response, requestId),
      });
    }
    return await response.blob();
  } finally {
    activeRequestControllers.delete(controller);
  }
}
