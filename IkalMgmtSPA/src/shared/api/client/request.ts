import { environment } from "@shared/config/environment";
import type { ApiLocale, ApiSuccess } from "@shared/api/contracts/api-response";

import { HttpTransport, type RetryMode } from "./transport";
import { cookieSessionStrategy } from "./session-strategy";

const defaultTransport = new HttpTransport({
  baseUrl: environment.apiBaseUrl,
  ...(environment.authMode === "local-cookie"
    ? { session: cookieSessionStrategy }
    : {}),
});

const inFlightMutations = new Map<string, Promise<ApiSuccess<unknown>>>();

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

export function apiRequest<T>(
  options: ApiRequestOptions<T>,
): Promise<ApiSuccess<T>> {
  const method = (options.method ?? "GET").toUpperCase();
  if (["GET", "HEAD", "OPTIONS"].includes(method)) {
    return defaultTransport.request(options);
  }

  const key = `${method}:${options.operationKey}:${options.path}`;
  const existing = inFlightMutations.get(key);
  if (existing !== undefined) {
    return existing as Promise<ApiSuccess<T>>;
  }

  // Management mutations never retry automatically. Repeating an operation is
  // always an explicit user decision after the latest backend state is loaded.
  const request = defaultTransport.request({ ...options, retryMode: "none" });
  inFlightMutations.set(key, request);
  const cleanup = () => {
    if (inFlightMutations.get(key) === request) inFlightMutations.delete(key);
  };
  void request.then(cleanup, cleanup);
  return request;
}
