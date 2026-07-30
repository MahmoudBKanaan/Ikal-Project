type AppEnvironment = "local" | "development" | "staging" | "production";

export interface PublicEnvironmentSource {
  readonly apiBaseUrl: string;
  readonly appEnvironment: string;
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

export function createEnvironment(source: PublicEnvironmentSource) {
  return Object.freeze({
    apiBaseUrl: readApiBaseUrl(source.apiBaseUrl),
    appEnvironment: readAppEnvironment(source.appEnvironment),
    releaseId: readRequiredValue("VITE_RELEASE_ID", source.releaseId),
  });
}

export const environment = createEnvironment({
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL,
  appEnvironment: import.meta.env.VITE_APP_ENV,
  releaseId: import.meta.env.VITE_RELEASE_ID,
});
