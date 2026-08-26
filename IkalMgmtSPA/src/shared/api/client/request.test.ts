import { delay, http, HttpResponse } from "msw";

import {
  apiRequest,
  apiFileRequest,
  cancelActiveApiRequests,
  dangerousApiMutation,
} from "./request";
import { server } from "@test/mocks/server";

describe("apiRequest", () => {
  it("propagates request and correlation IDs for file transport", async () => {
    const correlationId = "10000000-0000-4000-8000-000000000001";
    server.use(
      http.get("*/api/v1/file", ({ request }) => {
        expect(request.headers.get("X-Request-Id")).toMatch(/^[0-9a-f-]{36}$/u);
        expect(request.headers.get("X-Correlation-Id")).toBe(correlationId);
        return new HttpResponse(new Uint8Array([1, 2, 3]), {
          status: 200,
          headers: { "Content-Type": "application/octet-stream" },
        });
      }),
    );
    await expect(
      apiFileRequest({
        operationKey: "file.download",
        path: "/api/v1/file",
        locale: "en",
        correlationId,
      }),
    ).resolves.toMatchObject({ size: 3, type: "application/octet-stream" });
  });

  it("retains only safe response IDs when a file request fails", async () => {
    const requestId = "00000000-0000-4000-8000-000000000009";
    server.use(
      http.get("*/api/v1/failing-file", () =>
        HttpResponse.text("unsafe provider detail", {
          status: 503,
          headers: {
            "X-Request-Id": requestId,
            "X-Correlation-Id": "unsafe-correlation",
          },
        }),
      ),
    );
    await expect(
      apiFileRequest({
        operationKey: "file.download-failure",
        path: "/api/v1/failing-file",
        locale: "en",
      }),
    ).rejects.toMatchObject({
      state: { supportIds: { requestId } },
    });
  });

  it("sends Accept-Language and consumes response locale and direction", async () => {
    server.use(
      http.get("*/api/v1/example", ({ request }) => {
        expect(request.headers.get("Accept-Language")).toBe("ar");
        return HttpResponse.json({
          success: true,
          data: { id: "example" },
          error: null,
          meta: {
            requestId: "00000000-0000-4000-8000-000000000001",
            timestamp: "2026-01-01T00:00:00Z",
            locale: "ar",
            direction: "RTL",
          },
        });
      }),
    );

    const result = await apiRequest({
      operationKey: "example.read",
      path: "/api/v1/example",
      locale: "ar",
      parseData: (data) => data,
    });

    expect(result.meta.requestId).toBe("00000000-0000-4000-8000-000000000001");
    expect(document.documentElement).toHaveAttribute("lang", "ar");
    expect(document.documentElement).toHaveAttribute("dir", "rtl");
  });

  it("coalesces duplicate in-flight mutations", async () => {
    let requests = 0;
    server.use(
      http.post("*/api/v1/example", async () => {
        requests += 1;
        await new Promise((resolve) => setTimeout(resolve, 20));
        return HttpResponse.json({
          success: true,
          data: { updated: true },
          error: null,
          meta: {
            requestId: "00000000-0000-4000-8000-000000000001",
            timestamp: "2026-01-01T00:00:00Z",
            locale: "en",
            direction: "LTR",
          },
        });
      }),
    );
    const mutation = () =>
      apiRequest({
        operationKey: "example.update",
        path: "/api/v1/example",
        locale: "en",
        method: "POST",
        parseData: (data) => data,
      });

    await Promise.all([mutation(), mutation()]);

    expect(requests).toBe(1);
  });

  it("never retries a mutation automatically", async () => {
    let requests = 0;
    server.use(
      http.post("*/api/v1/failing-mutation", () => {
        requests += 1;
        return HttpResponse.json(
          {
            success: false,
            data: null,
            error: {
              code: "SERVER_ERROR",
              message: "Unavailable",
              details: {},
            },
            meta: {
              requestId: "00000000-0000-4000-8000-000000000001",
              timestamp: "2026-01-01T00:00:00Z",
              locale: "en",
              direction: "LTR",
            },
          },
          { status: 500 },
        );
      }),
    );

    await expect(
      apiRequest({
        operationKey: "example.failing-mutation",
        path: "/api/v1/failing-mutation",
        locale: "en",
        method: "POST",
        parseData: (data) => data,
        retryMode: "approved-idempotent",
        idempotencyKey: crypto.randomUUID(),
      }),
    ).rejects.toThrow();
    expect(requests).toBe(1);
  });

  it("requires replay protection for dangerous mutations without enabling retries", async () => {
    let requests = 0;
    server.use(
      http.post("*/api/v1/protected-mutation", ({ request }) => {
        requests += 1;
        expect(request.headers.get("Idempotency-Key")).toBe("operation-123");
        return HttpResponse.json(
          {
            success: false,
            data: null,
            error: {
              code: "PROVIDER_UNAVAILABLE",
              message: "untrusted backend prose",
              messageAr: null,
              details: [],
              fieldErrors: [],
            },
            meta: {
              requestId: "00000000-0000-4000-8000-000000000001",
              timestamp: "2026-01-01T00:00:00Z",
              locale: "en",
              direction: "LTR",
            },
          },
          { status: 503 },
        );
      }),
    );

    await expect(
      dangerousApiMutation({
        operationKey: "example.protected",
        path: "/api/v1/protected-mutation",
        locale: "en",
        method: "POST",
        parseData: (data) => data,
        replayProtection: {
          kind: "idempotency-key",
          value: "operation-123",
        },
      }),
    ).rejects.toThrow();
    expect(requests).toBe(1);
    expect(() =>
      dangerousApiMutation({
        operationKey: "example.invalid-protection",
        path: "/api/v1/protected-mutation",
        locale: "en",
        method: "POST",
        parseData: (data) => data,
        replayProtection: { kind: "single-use-token", value: " " },
      }),
    ).toThrow("must not be empty");
  });

  it("cancels active mutations before a scope transition", async () => {
    server.use(
      http.post("*/api/v1/slow-mutation", async () => {
        await delay("infinite");
        return HttpResponse.json({});
      }),
    );
    const mutation = apiRequest({
      operationKey: "example.slow-mutation",
      path: "/api/v1/slow-mutation",
      locale: "en",
      method: "POST",
      parseData: (data) => data,
    });
    cancelActiveApiRequests("scope-change");
    await expect(mutation).rejects.toThrow();
  });
});
