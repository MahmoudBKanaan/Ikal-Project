import { createEnvironment } from "./environment";

describe("createEnvironment", () => {
  it("creates an immutable validated environment", () => {
    const result = createEnvironment({
      apiBaseUrl: "https://api.example.test",
      appEnvironment: "staging",
      releaseId: "release-1",
    });

    expect(result.apiBaseUrl.href).toBe("https://api.example.test/");
    expect(result.appEnvironment).toBe("staging");
    expect(result.releaseId).toBe("release-1");
    expect(Object.isFrozen(result)).toBe(true);
  });

  it("rejects blank required values", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: " ",
        appEnvironment: "local",
        releaseId: "test",
      }),
    ).toThrow("Missing required public environment value: VITE_API_BASE_URL");
  });

  it("rejects unsupported environment names", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: "https://api.example.test",
        appEnvironment: "preview",
        releaseId: "test",
      }),
    ).toThrow("VITE_APP_ENV is invalid");
  });

  it("rejects non-absolute API URLs", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: "/api",
        appEnvironment: "local",
        releaseId: "test",
      }),
    ).toThrow("VITE_API_BASE_URL must be an absolute URL");
  });
});
