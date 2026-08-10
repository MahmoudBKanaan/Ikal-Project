import { createEnvironment } from "./environment";

describe("createEnvironment", () => {
  it("creates an immutable validated environment", () => {
    const result = createEnvironment({
      apiBaseUrl: "https://api.example.test",
      appEnvironment: "staging",
      authMode: "disabled",
      dataSource: "backend",
      releaseId: "release-1",
    });

    expect(result.apiBaseUrl.href).toBe("https://api.example.test/");
    expect(result.appEnvironment).toBe("staging");
    expect(result.authMode).toBe("disabled");
    expect(result.dataSource).toBe("backend");
    expect(result.releaseId).toBe("release-1");
    expect(Object.isFrozen(result)).toBe(true);
  });

  it("rejects blank required values", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: " ",
        appEnvironment: "local",
        authMode: "local-cookie",
        dataSource: "backend",
        releaseId: "test",
      }),
    ).toThrow("Missing required public environment value: VITE_API_BASE_URL");
  });

  it("rejects unsupported environment names", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: "https://api.example.test",
        appEnvironment: "preview",
        authMode: "disabled",
        dataSource: "backend",
        releaseId: "test",
      }),
    ).toThrow("VITE_APP_ENV is invalid");
  });

  it("rejects non-absolute API URLs", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: "/api",
        appEnvironment: "local",
        authMode: "local-cookie",
        dataSource: "backend",
        releaseId: "test",
      }),
    ).toThrow("VITE_API_BASE_URL must be an absolute URL");
  });

  it("rejects runtime mock or fixture data sources", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: "http://localhost:8080",
        appEnvironment: "development",
        authMode: "local-cookie",
        dataSource: "mock",
        releaseId: "test",
      }),
    ).toThrow(
      "VITE_DATA_SOURCE must be backend; runtime mocks and fallback datasets are prohibited",
    );
  });

  it("rejects local cookie authentication outside local/development", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: "https://api.example.test",
        appEnvironment: "production",
        authMode: "local-cookie",
        dataSource: "backend",
        releaseId: "test",
      }),
    ).toThrow(
      "Local cookie authentication is restricted to local/development environments",
    );
  });
});
