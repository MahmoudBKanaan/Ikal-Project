import type { ApiLocale, ApiSuccess } from "@shared/api/contracts/api-response";
import {
  ApiContractError,
  parseApiResponse,
} from "@shared/api/contracts/api-response";
import { applyApiMetaToDocument } from "@shared/localization/api-meta";

import { RateLimitRegistry, parseRetryAfter } from "./rate-limit";
import { RefreshQueue } from "./refresh-queue";
import {
  anonymousSessionStrategy,
  type SessionTransportStrategy,
} from "./session-strategy";
import {
  HttpTransportError,
  statusToFailureKind,
  type SafeSupportIds,
  type TransportFailureKind,
} from "./transport-state";

export type RetryMode = "none" | "safe-read" | "approved-idempotent";

export interface SafeTransportLogEvent {
  readonly event:
    | "request-retry"
    | "request-failure"
    | "session-refresh"
    | "rate-limit-block";
  readonly operationKey: string;
  readonly attempt: number;
  readonly status: number | null;
}

export interface HttpTransportDependencies {
  readonly baseUrl: URL;
  readonly session?: SessionTransportStrategy;
  readonly timeoutMs?: number;
  readonly sendCorrelationHeader?: boolean;
  readonly fetch?: typeof fetch;
  readonly now?: () => number;
  readonly sleep?: (milliseconds: number) => Promise<void>;
  readonly log?: (event: SafeTransportLogEvent) => void;
}

export interface HttpTransportRequest<T> {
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

const safeMethods = new Set(["GET", "HEAD", "OPTIONS"]);
const uuidPattern =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu;

function safeReturnedIds(
  response: Response,
  envelopeRequestId?: string,
): SafeSupportIds {
  const headerRequestId = response.headers.get("X-Request-Id");
  const correlationId = response.headers.get("X-Correlation-Id");
  const requestId =
    headerRequestId && uuidPattern.test(headerRequestId)
      ? headerRequestId
      : envelopeRequestId && uuidPattern.test(envelopeRequestId)
        ? envelopeRequestId
        : undefined;
  return {
    ...(requestId === undefined ? {} : { requestId }),
    ...(correlationId && uuidPattern.test(correlationId)
      ? { correlationId }
      : {}),
  };
}

function createTransportError(
  kind: TransportFailureKind,
  supportIds: SafeSupportIds = {},
): HttpTransportError {
  return new HttpTransportError({
    kind,
    status: null,
    retryAt: null,
    apiError: null,
    meta: null,
    supportIds,
  });
}

function resolveRetryMode(method: string, requested?: RetryMode): RetryMode {
  if (requested !== undefined) return requested;
  return safeMethods.has(method) ? "safe-read" : "none";
}

function validateRetryPolicy(
  method: string,
  retryMode: RetryMode,
  idempotencyKey?: string,
): void {
  if (retryMode === "safe-read" && !safeMethods.has(method)) {
    throw new Error(
      "safe-read retry is allowed only for GET, HEAD, or OPTIONS",
    );
  }
  if (
    retryMode === "approved-idempotent" &&
    (idempotencyKey === undefined || idempotencyKey.length === 0)
  ) {
    throw new Error("approved-idempotent retry requires an idempotency key");
  }
}

export class HttpTransport {
  private readonly session: SessionTransportStrategy;
  private readonly timeoutMs: number;
  private readonly fetchImplementation: typeof fetch;
  private readonly sendCorrelationHeader: boolean;
  private readonly now: () => number;
  private readonly sleep: (milliseconds: number) => Promise<void>;
  private readonly log: (event: SafeTransportLogEvent) => void;
  private readonly refreshQueue = new RefreshQueue();
  private readonly rateLimits = new RateLimitRegistry();

  constructor(private readonly dependencies: HttpTransportDependencies) {
    this.session = dependencies.session ?? anonymousSessionStrategy;
    this.timeoutMs = dependencies.timeoutMs ?? 15_000;
    this.fetchImplementation =
      dependencies.fetch ?? ((input, init) => fetch(input, init));
    this.sendCorrelationHeader =
      dependencies.sendCorrelationHeader ??
      (typeof window !== "undefined" &&
        dependencies.baseUrl.origin === window.location.origin);
    this.now = dependencies.now ?? Date.now;
    this.sleep =
      dependencies.sleep ??
      ((milliseconds) =>
        new Promise((resolve) => {
          setTimeout(resolve, milliseconds);
        }));
    this.log = dependencies.log ?? (() => undefined);
  }

  async request<T>(request: HttpTransportRequest<T>): Promise<ApiSuccess<T>> {
    const method = (request.method ?? "GET").toUpperCase();
    const retryMode = resolveRetryMode(method, request.retryMode);
    validateRetryPolicy(method, retryMode, request.idempotencyKey);
    const maximumAttempts = retryMode === "none" ? 1 : 3;
    const correlationId = request.correlationId ?? crypto.randomUUID();
    let refreshAttempted = false;

    for (let attempt = 1; attempt <= maximumAttempts; attempt += 1) {
      const blockedUntil = this.rateLimits.getRetryAt(
        request.operationKey,
        this.now(),
      );
      if (blockedUntil !== null) {
        this.log({
          event: "rate-limit-block",
          operationKey: request.operationKey,
          attempt,
          status: 429,
        });
        throw new HttpTransportError({
          kind: "rate-limited",
          status: 429,
          retryAt: new Date(blockedUntil).toISOString(),
          apiError: null,
          meta: null,
          supportIds: {},
        });
      }

      const requestId = crypto.randomUUID();
      const headers = new Headers(request.headers);
      headers.set("Accept", "application/json");
      headers.set("Accept-Language", request.locale);
      headers.set("X-Request-Id", requestId);
      if (this.sendCorrelationHeader) {
        headers.set("X-Correlation-Id", correlationId);
      }
      if (request.idempotencyKey !== undefined) {
        headers.set("Idempotency-Key", request.idempotencyKey);
      }
      await this.session.authorize(headers, method);

      let response: Response;
      try {
        response = await this.executeFetch(request, method, headers);
      } catch (error) {
        const kind =
          request.signal?.aborted === true
            ? "cancelled"
            : error instanceof DOMException && error.name === "TimeoutError"
              ? "timeout"
              : "offline";
        if (attempt < maximumAttempts && kind !== "cancelled") {
          this.log({
            event: "request-retry",
            operationKey: request.operationKey,
            attempt,
            status: null,
          });
          await this.sleep(200 * 2 ** (attempt - 1));
          continue;
        }
        throw createTransportError(kind);
      }

      if (
        response.status === 401 &&
        this.session.canRefresh &&
        !refreshAttempted
      ) {
        refreshAttempted = true;
        this.log({
          event: "session-refresh",
          operationKey: request.operationKey,
          attempt,
          status: 401,
        });
        if (await this.refreshQueue.run(() => this.session.refresh())) {
          attempt -= 1;
          continue;
        }
      }

      let parsed;
      try {
        const payload: unknown = await response.json();
        parsed = parseApiResponse(payload, request.parseData);
        applyApiMetaToDocument(parsed.meta);
      } catch (error) {
        if (
          response.status >= 500 &&
          attempt < maximumAttempts &&
          !(error instanceof ApiContractError)
        ) {
          await this.sleep(200 * 2 ** (attempt - 1));
          continue;
        }
        throw new HttpTransportError({
          kind: response.status >= 500 ? "server-error" : "contract-error",
          status: response.status,
          retryAt: null,
          apiError: null,
          meta: null,
          supportIds: safeReturnedIds(response),
        });
      }

      const supportIds = safeReturnedIds(response, parsed.meta.requestId);
      if (response.ok && parsed.success) return parsed;

      if (response.status === 429) {
        const retryAt = parseRetryAfter(
          response.headers.get("Retry-After"),
          this.now(),
        );
        if (retryAt !== null) {
          this.rateLimits.block(request.operationKey, retryAt);
        }
        throw new HttpTransportError({
          kind: "rate-limited",
          status: 429,
          retryAt: retryAt === null ? null : new Date(retryAt).toISOString(),
          apiError: parsed.success ? null : parsed.error,
          meta: parsed.meta,
          supportIds,
        });
      }

      if (response.status >= 500 && attempt < maximumAttempts) {
        this.log({
          event: "request-retry",
          operationKey: request.operationKey,
          attempt,
          status: response.status,
        });
        await this.sleep(200 * 2 ** (attempt - 1));
        continue;
      }

      this.log({
        event: "request-failure",
        operationKey: request.operationKey,
        attempt,
        status: response.status,
      });
      throw new HttpTransportError({
        kind: statusToFailureKind(response.status),
        status: response.status,
        retryAt: null,
        apiError: parsed.success ? null : parsed.error,
        meta: parsed.meta,
        supportIds,
      });
    }

    throw createTransportError("server-error");
  }

  private async executeFetch<T>(
    request: HttpTransportRequest<T>,
    method: string,
    headers: Headers,
  ): Promise<Response> {
    const controller = new AbortController();
    const timeout = setTimeout(() => {
      controller.abort(new DOMException("Request timed out", "TimeoutError"));
    }, request.timeoutMs ?? this.timeoutMs);
    const cancel = () => {
      controller.abort(request.signal?.reason);
    };
    if (request.signal?.aborted === true) {
      cancel();
    } else {
      request.signal?.addEventListener("abort", cancel, { once: true });
    }

    try {
      return await this.fetchImplementation(
        new URL(request.path.replace(/^\//u, ""), this.dependencies.baseUrl),
        {
          method,
          headers,
          ...(request.body === undefined ? {} : { body: request.body }),
          credentials: this.session.credentials,
          signal: controller.signal,
        },
      );
    } catch (error) {
      if (
        controller.signal.reason instanceof DOMException &&
        controller.signal.reason.name === "TimeoutError"
      ) {
        throw controller.signal.reason;
      }
      throw error;
    } finally {
      clearTimeout(timeout);
      request.signal?.removeEventListener("abort", cancel);
    }
  }
}
