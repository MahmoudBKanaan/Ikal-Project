import { checkBackendReadiness } from "./backend-readiness";

describe("backend readiness adapter", () => {
  it("recognizes an UP readiness response", async () => {
    const fetchImplementation = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ status: "UP" }), {
        headers: { "Content-Type": "application/json" },
        status: 200,
      }),
    );

    await expect(
      checkBackendReadiness({
        baseUrl: new URL("https://api.example.test"),
        fetchImplementation,
      }),
    ).resolves.toBe(true);
    expect(fetchImplementation).toHaveBeenCalledWith(
      new URL("https://api.example.test/actuator/health/readiness"),
      expect.objectContaining({ credentials: "omit", method: "GET" }),
    );
  });

  it.each([
    [
      "a DOWN readiness response",
      new Response('{"status":"DOWN"}', { status: 503 }),
    ],
    ["an invalid readiness response", new Response("{}", { status: 200 })],
  ])("reports unavailable for %s", async (_case, response) => {
    await expect(
      checkBackendReadiness({
        baseUrl: new URL("https://api.example.test"),
        fetchImplementation: vi.fn().mockResolvedValue(response),
      }),
    ).resolves.toBe(false);
  });

  it("reports unavailable when the backend cannot be reached", async () => {
    await expect(
      checkBackendReadiness({
        baseUrl: new URL("https://api.example.test"),
        fetchImplementation: vi
          .fn()
          .mockRejectedValue(new TypeError("offline")),
      }),
    ).resolves.toBe(false);
  });
});
