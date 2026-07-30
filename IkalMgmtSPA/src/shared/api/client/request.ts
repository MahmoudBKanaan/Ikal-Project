import { environment } from "@shared/config/environment";
import type { ApiLocale, ApiSuccess } from "@shared/api/contracts/api-response";

import { HttpTransport, type RetryMode } from "./transport";

const defaultTransport = new HttpTransport({
  baseUrl: environment.apiBaseUrl,
});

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
  return defaultTransport.request(options);
}
