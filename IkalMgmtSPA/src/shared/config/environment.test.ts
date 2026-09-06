import { createEnvironment } from "./environment";

describe("createEnvironment", () => {
  it("restricts password authentication to demo", () => {
    const source = {
      apiBaseUrl: "http://127.0.0.1:8180",
      appEnvironment: "demo",
      authMode: "local-password",
      dataSource: "backend",
      releaseId: "demo",
    };
    expect(createEnvironment(source).authMode).toBe("local-password");
    expect(() =>
      createEnvironment({ ...source, appEnvironment: "local" }),
    ).toThrow("restricted");
    expect(() =>
      createEnvironment({
        ...source,
        apiBaseUrl: "https://example.test",
        appEnvironment: "production",
      }),
    ).toThrow("restricted");
  });

  it("creates an immutable validated environment", () => {
    const result = createEnvironment({
      apiBaseUrl: "https://api.example.test",
      appEnvironment: "staging",
      authMode: "oidc",
      dataSource: "backend",
      releaseId: "release-1",
    });

    expect(result.apiBaseUrl.href).toBe("https://api.example.test/");
    expect(result.appEnvironment).toBe("staging");
    expect(result.authMode).toBe("oidc");
    expect(result.dataSource).toBe("backend");
    expect(result.releaseId).toBe("release-1");
    expect(Object.isFrozen(result)).toBe(true);
  });

  it("rejects blank required values", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: " ",
        appEnvironment: "local",
        authMode: "test-adapter",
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
        authMode: "oidc",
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
        authMode: "test-adapter",
        dataSource: "backend",
        releaseId: "test",
      }),
    ).toThrow("VITE_API_BASE_URL must be an absolute URL");
  });

  it("fails closed for insecure remote API URLs and malformed releases", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: "http://api.example.test",
        appEnvironment: "production",
        authMode: "oidc",
        dataSource: "backend",
        releaseId: "release-1",
      }),
    ).toThrow("must use HTTPS");
    expect(() =>
      createEnvironment({
        apiBaseUrl: "https://api.example.test",
        appEnvironment: "production",
        authMode: "oidc",
        dataSource: "backend",
        releaseId: "release id with spaces",
      }),
    ).toThrow("VITE_RELEASE_ID is invalid");
  });

  it("allows private-network HTTP only in local development", () => {
    const local = createEnvironment({
      apiBaseUrl: "http://192.168.8.3:8080",
      appEnvironment: "local",
      authMode: "oidc",
      dataSource: "backend",
      releaseId: "lan-dev",
    });
    expect(local.apiBaseUrl.origin).toBe("http://192.168.8.3:8080");

    expect(() =>
      createEnvironment({
        apiBaseUrl: "http://192.168.8.3:8080",
        appEnvironment: "production",
        authMode: "oidc",
        dataSource: "backend",
        releaseId: "production",
      }),
    ).toThrow("must use HTTPS");
    expect(() =>
      createEnvironment({
        apiBaseUrl: "http://203.0.113.8:8080",
        appEnvironment: "development",
        authMode: "oidc",
        dataSource: "backend",
        releaseId: "dev",
      }),
    ).toThrow("must use HTTPS");
  });

  it("rejects runtime mock or fixture data sources", () => {
    for (const dataSource of ["mock", "msw", "fixture", "vite", ""]) {
      expect(() =>
        createEnvironment({
          apiBaseUrl: "http://localhost:8080",
          appEnvironment: "development",
          authMode: "oidc",
          dataSource,
          releaseId: "test",
        }),
      ).toThrow(/VITE_DATA_SOURCE/u);
    }
  });

  it("restricts the isolated test adapter to local environments", () => {
    expect(() =>
      createEnvironment({
        apiBaseUrl: "https://api.example.test",
        appEnvironment: "production",
        authMode: "test-adapter",
        dataSource: "backend",
        releaseId: "test",
      }),
    ).toThrow(
      "The isolated authentication test adapter is restricted to local test environments",
    );
  });
});
