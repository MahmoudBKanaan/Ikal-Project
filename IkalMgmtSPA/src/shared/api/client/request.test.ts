import { http, HttpResponse } from "msw";

import { apiRequest } from "./request";
import { server } from "@test/mocks/server";

describe("apiRequest", () => {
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
});
