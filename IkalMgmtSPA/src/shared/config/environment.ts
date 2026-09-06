import { isLocalDevelopmentHost } from "./local-development-host";

type AppEnvironment =
  "local" | "development" | "demo" | "staging" | "production";
type AuthMode = "oidc" | "test-adapter" | "local-password";

export interface PublicEnvironmentSource {
  readonly apiBaseUrl: string;
  readonly appEnvironment: string;
  readonly authMode: string;
  readonly dataSource: string;
  readonly releaseId: string;
}

function readRequiredValue(name: string, value: string): string {
  if (value.trim().length === 0) {
    throw new Error(`Missing required public environment value: ${name}`);
  }

  return value;
}

function readAppEnvironment(value: string): AppEnvironment {
  const requiredValue = readRequiredValue("VITE_APP_ENV", value);

  switch (requiredValue) {
    case "local":
    case "development":
    case "demo":
    case "staging":
    case "production":
      return requiredValue;
    default:
      throw new Error("VITE_APP_ENV is invalid");
  }
}

function readApiBaseUrl(value: string, appEnvironment: AppEnvironment): URL {
  const requiredValue = readRequiredValue("VITE_API_BASE_URL", value);

  let url: URL;
  try {
    url =
      appEnvironment === "demo" && requiredValue === "/"
        ? new URL(window.location.origin)
        : new URL(requiredValue);
  } catch {
    throw new Error("VITE_API_BASE_URL must be an absolute URL");
  }
  const canonicalDevelopment =
    (appEnvironment === "local" ||
      appEnvironment === "development" ||
      appEnvironment === "demo") &&
    isLocalDevelopmentHost(url.hostname);
  if (url.protocol !== "https:" && !canonicalDevelopment) {
    throw new Error(
      "VITE_API_BASE_URL must use HTTPS outside canonical local development",
    );
  }
  if (url.username !== "" || url.password !== "" || url.hash !== "") {
    throw new Error(
      "VITE_API_BASE_URL must not contain credentials or fragments",
    );
  }
  return url;
}

function readReleaseId(value: string): string {
  const releaseId = readRequiredValue("VITE_RELEASE_ID", value);
  if (!/^[a-z0-9][a-z0-9._-]{0,127}$/iu.test(releaseId)) {
    throw new Error("VITE_RELEASE_ID is invalid");
  }
  return releaseId;
}

function readDataSource(value: string): "backend" {
  const requiredValue = readRequiredValue("VITE_DATA_SOURCE", value);

  if (requiredValue !== "backend") {
    throw new Error(
      "VITE_DATA_SOURCE must be backend; runtime mocks and fallback datasets are prohibited",
    );
  }

  return requiredValue;
}

function readAuthMode(value: string, appEnvironment: AppEnvironment): AuthMode {
  const requiredValue = readRequiredValue("VITE_AUTH_MODE", value);

  if (
    requiredValue !== "oidc" &&
    requiredValue !== "test-adapter" &&
    requiredValue !== "local-password"
  ) {
    throw new Error("VITE_AUTH_MODE is invalid");
  }
  if (requiredValue === "local-password" && appEnvironment !== "demo") {
    throw new Error(
      "Local password authentication is restricted to the demo environment",
    );
  }
  if (requiredValue === "test-adapter" && appEnvironment !== "local") {
    throw new Error(
      "The isolated authentication test adapter is restricted to local test environments",
    );
  }

  return requiredValue;
}

export function createEnvironment(source: PublicEnvironmentSource) {
  const appEnvironment = readAppEnvironment(source.appEnvironment);
  return Object.freeze({
    apiBaseUrl: readApiBaseUrl(source.apiBaseUrl, appEnvironment),
    appEnvironment,
    authMode: readAuthMode(source.authMode, appEnvironment),
    dataSource: readDataSource(source.dataSource),
    releaseId: readReleaseId(source.releaseId),
  });
}

export const environment = createEnvironment({
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL,
  appEnvironment: import.meta.env.VITE_APP_ENV,
  authMode: import.meta.env.VITE_AUTH_MODE,
  dataSource: import.meta.env.VITE_DATA_SOURCE,
  releaseId: import.meta.env.VITE_RELEASE_ID,
});
