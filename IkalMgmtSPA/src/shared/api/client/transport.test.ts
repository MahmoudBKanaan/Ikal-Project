import { vi } from "vitest";

import { HttpTransport } from "./transport";
import { HttpTransportError, statusToFailureKind } from "./transport-state";
import type { SessionTransportStrategy } from "./session-strategy";
import { testCookieAuthAdapter } from "@shared/auth/test-cookie-auth-adapter";

const meta = {
  requestId: "00000000-0000-4000-8000-000000000001",
  timestamp: "2026-01-01T00:00:00Z",
  locale: "en",
  direction: "LTR",
};

function successResponse(
  data: unknown = { id: "one" },
  headers?: HeadersInit,
): Response {
  return new Response(
    JSON.stringify({ success: true, data, error: null, meta }),
    { status: 200, ...(headers === undefined ? {} : { headers }) },
  );
}

function failureResponse(status: number, headers?: HeadersInit): Response {
  return new Response(
    JSON.stringify({
      success: false,
      data: null,
      error: {
        code: `http.${String(status)}`,
        message: "Safe failure",
        messageAr: null,
        details: [],
        fieldErrors: [],
      },
      meta,
    }),
    { status, ...(headers === undefined ? {} : { headers }) },
  );
}

function requestOptions(
  overrides: Partial<Parameters<HttpTransport["request"]>[0]> = {},
) {
  return {
    operationKey: "example.read",
    path: "/api/v1/example" as const,
    locale: "en" as const,
    parseData: (data: unknown) => data,
    ...overrides,
  };
}

describe("HttpTransport", () => {
  it("centralizes URL, headers, credentials, tracing, and response IDs", async () => {
    const fetchMock = vi.fn<typeof fetch>((_input, init) => {
      const headers = new Headers(init?.headers);
      expect(headers.get("Accept-Language")).toBe("en");
      expect(headers.get("X-Request-Id")).toMatch(/^[0-9a-f-]{36}$/u);
      expect(headers.get("X-Correlation-Id")).toBe(
        "10000000-0000-4000-8000-000000000001",
      );
      expect(init?.credentials).toBe("omit");
      return Promise.resolve(
        successResponse(undefined, {
          "X-Request-Id": meta.requestId,
          "X-Correlation-Id": "20000000-0000-4000-8000-000000000001",
        }),
      );
    });
    const transport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: fetchMock,
      sendCorrelationHeader: true,
    });

    const result = await transport.request(
      requestOptions({
        correlationId: "10000000-0000-4000-8000-000000000001",
      }),
    );

    expect(result.meta.requestId).toBe(meta.requestId);
    expect(fetchMock).toHaveBeenCalledOnce();
  });

  it("retries safe reads with a bounded policy", async () => {
    const fetchMock = vi
      .fn<typeof fetch>()
      .mockResolvedValueOnce(failureResponse(503))
      .mockResolvedValueOnce(successResponse());
    const sleep = vi.fn(async () => Promise.resolve());
    const transport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: fetchMock,
      sleep,
    });

    await transport.request(requestOptions());

    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(sleep).toHaveBeenCalledOnce();
  });

  it("never retries an ordinary mutation", async () => {
    const fetchMock = vi
      .fn<typeof fetch>()
      .mockResolvedValue(failureResponse(503));
    const transport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: fetchMock,
    });

    await expect(
      transport.request(requestOptions({ method: "POST" })),
    ).rejects.toMatchObject({
      state: { kind: "server-error", status: 503 },
    });
    expect(fetchMock).toHaveBeenCalledOnce();
  });

  it("includes local session credentials and echoes the CSRF cookie on mutations", async () => {
    document.cookie = "XSRF-TOKEN=local%2Dcsrf%2Dtoken; path=/";
    const fetchMock = vi.fn<typeof fetch>((_input, init) => {
      const headers = new Headers(init?.headers);
      expect(init?.credentials).toBe("include");
      expect(headers.get("X-XSRF-TOKEN")).toBe("local-csrf-token");
      return Promise.resolve(successResponse());
    });
    const transport = new HttpTransport({
      baseUrl: new URL("http://localhost:8080/"),
      fetch: fetchMock,
      session: testCookieAuthAdapter,
    });

    await transport.request(requestOptions({ method: "PATCH" }));

    expect(fetchMock).toHaveBeenCalledOnce();
  });

  it("does not send the CSRF header on safe reads", async () => {
    document.cookie = "XSRF-TOKEN=local-csrf-token; path=/";
    const fetchMock = vi.fn<typeof fetch>((_input, init) => {
      expect(new Headers(init?.headers).has("X-XSRF-TOKEN")).toBe(false);
      return Promise.resolve(successResponse());
    });
    const transport = new HttpTransport({
      baseUrl: new URL("http://localhost:8080/"),
      fetch: fetchMock,
      session: testCookieAuthAdapter,
    });

    await transport.request(requestOptions());
  });

  it("retries only explicitly approved idempotent mutations", async () => {
    const fetchMock = vi
      .fn<typeof fetch>()
      .mockResolvedValueOnce(failureResponse(503))
      .mockResolvedValueOnce(successResponse());
    const transport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: fetchMock,
      sleep: async () => Promise.resolve(),
    });

    await transport.request(
      requestOptions({
        method: "POST",
        retryMode: "approved-idempotent",
        idempotencyKey: "approved-key",
      }),
    );

    expect(fetchMock).toHaveBeenCalledTimes(2);
  });

  it("rejects unsafe retry declarations", async () => {
    const transport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: vi.fn<typeof fetch>(),
    });

    await expect(
      transport.request(
        requestOptions({ method: "POST", retryMode: "safe-read" }),
      ),
    ).rejects.toThrow("safe-read retry");
    await expect(
      transport.request(
        requestOptions({
          method: "POST",
          retryMode: "approved-idempotent",
        }),
      ),
    ).rejects.toThrow("requires an idempotency key");
  });

  it("uses one refresh operation for simultaneous 401 responses", async () => {
    let refreshed = false;
    let releaseRefresh: ((value: boolean) => void) | undefined;
    const refreshResult = new Promise<boolean>((resolve) => {
      releaseRefresh = resolve;
    });
    const refresh = vi.fn(async () => {
      const result = await refreshResult;
      refreshed = result;
      return result;
    });
    const session: SessionTransportStrategy = {
      credentials: "omit",
      canRefresh: true,
      authorize: () => Promise.resolve(),
      refresh,
    };
    const fetchMock = vi.fn<typeof fetch>(() =>
      Promise.resolve(refreshed ? successResponse() : failureResponse(401)),
    );
    const transport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: fetchMock,
      session,
    });

    const first = transport.request(requestOptions());
    const second = transport.request(
      requestOptions({ operationKey: "example.second" }),
    );
    await vi.waitFor(() => {
      expect(refresh).toHaveBeenCalledOnce();
    });
    releaseRefresh?.(true);

    await expect(Promise.all([first, second])).resolves.toHaveLength(2);
    expect(refresh).toHaveBeenCalledOnce();
  });

  it("respects Retry-After and blocks repeated actions", async () => {
    let now = Date.parse("2026-01-01T00:00:00Z");
    const fetchMock = vi
      .fn<typeof fetch>()
      .mockResolvedValue(failureResponse(429, { "Retry-After": "10" }));
    const transport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: fetchMock,
      now: () => now,
    });

    await expect(
      transport.request(requestOptions({ method: "POST" })),
    ).rejects.toMatchObject({
      state: {
        kind: "rate-limited",
        retryAt: "2026-01-01T00:00:10.000Z",
      },
    });
    await expect(
      transport.request(requestOptions({ method: "POST" })),
    ).rejects.toMatchObject({ state: { kind: "rate-limited" } });
    expect(fetchMock).toHaveBeenCalledOnce();

    now += 11_000;
    await expect(
      transport.request(requestOptions({ method: "POST" })),
    ).rejects.toBeInstanceOf(HttpTransportError);
    expect(fetchMock).toHaveBeenCalledTimes(2);
  });

  it("maps offline, timeout, and caller cancellation distinctly", async () => {
    const offlineTransport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: vi.fn<typeof fetch>(() =>
        Promise.reject(new TypeError("network unavailable")),
      ),
    });
    await expect(
      offlineTransport.request(requestOptions({ method: "POST" })),
    ).rejects.toMatchObject({ state: { kind: "offline" } });

    const abortingFetch = vi.fn<typeof fetch>((_input, init) => {
      return new Promise((_resolve, reject) => {
        const signal = init?.signal;
        if (signal?.aborted === true) {
          reject(
            signal.reason instanceof Error
              ? signal.reason
              : new DOMException("Request aborted", "AbortError"),
          );
          return;
        }
        signal?.addEventListener("abort", () => {
          reject(
            signal.reason instanceof Error
              ? signal.reason
              : new DOMException("Request aborted", "AbortError"),
          );
        });
      });
    });
    const timeoutTransport = new HttpTransport({
      baseUrl: new URL("https://api.example.test/"),
      fetch: abortingFetch,
      timeoutMs: 1,
    });
    await expect(
      timeoutTransport.request(requestOptions({ method: "POST" })),
    ).rejects.toMatchObject({ state: { kind: "timeout" } });

    const controller = new AbortController();
    controller.abort();
    await expect(
      timeoutTransport.request(
        requestOptions({ method: "POST", signal: controller.signal }),
      ),
    ).rejects.toMatchObject({ state: { kind: "cancelled" } });
  });
});

describe("HTTP status state contract", () => {
  it.each([
    [401, "unauthenticated"],
    [403, "permission-denied"],
    [404, "not-found-or-concealed"],
    [409, "conflict"],
    [422, "validation"],
    [429, "rate-limited"],
    [500, "server-error"],
    [400, "contract-error"],
  ] as const)("maps %i to %s", (status, kind) => {
    expect(statusToFailureKind(status)).toBe(kind);
  });
});
