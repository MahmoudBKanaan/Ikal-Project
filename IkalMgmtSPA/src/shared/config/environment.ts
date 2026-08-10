type AppEnvironment = "local" | "development" | "staging" | "production";
type AuthMode = "local-cookie" | "disabled";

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
    case "staging":
    case "production":
      return requiredValue;
    default:
      throw new Error("VITE_APP_ENV is invalid");
  }
}

function readApiBaseUrl(value: string): URL {
  const requiredValue = readRequiredValue("VITE_API_BASE_URL", value);

  try {
    return new URL(requiredValue);
  } catch {
    throw new Error("VITE_API_BASE_URL must be an absolute URL");
  }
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

  if (requiredValue !== "local-cookie" && requiredValue !== "disabled") {
    throw new Error("VITE_AUTH_MODE is invalid");
  }
  if (
    requiredValue === "local-cookie" &&
    appEnvironment !== "local" &&
    appEnvironment !== "development"
  ) {
    throw new Error(
      "Local cookie authentication is restricted to local/development environments",
    );
  }

  return requiredValue;
}

export function createEnvironment(source: PublicEnvironmentSource) {
  const appEnvironment = readAppEnvironment(source.appEnvironment);
  return Object.freeze({
    apiBaseUrl: readApiBaseUrl(source.apiBaseUrl),
    appEnvironment,
    authMode: readAuthMode(source.authMode, appEnvironment),
    dataSource: readDataSource(source.dataSource),
    releaseId: readRequiredValue("VITE_RELEASE_ID", source.releaseId),
  });
}

export const environment = createEnvironment({
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL,
  appEnvironment: import.meta.env.VITE_APP_ENV,
  authMode: import.meta.env.VITE_AUTH_MODE,
  dataSource: import.meta.env.VITE_DATA_SOURCE,
  releaseId: import.meta.env.VITE_RELEASE_ID,
});
