import {
  readUnknownJson,
  transportFetch,
  type FetchImplementation,
} from "@shared/api/client/fetch-bridge";
import { environment } from "@shared/config/environment";

const readinessPath = "/actuator/health/readiness";

export async function checkBackendReadiness({
  baseUrl = environment.apiBaseUrl,
  fetchImplementation,
  timeoutMs = 5_000,
}: {
  readonly baseUrl?: URL;
  readonly fetchImplementation?: FetchImplementation;
  readonly timeoutMs?: number;
} = {}): Promise<boolean> {
  const controller = new AbortController();
  const timeout = globalThis.setTimeout(() => {
    controller.abort();
  }, timeoutMs);

  try {
    const response = await transportFetch(
      fetchImplementation,
      new URL(readinessPath, baseUrl),
      {
        cache: "no-store",
        credentials: "omit",
        headers: { Accept: "application/json" },
        method: "GET",
        signal: controller.signal,
      },
    );
    if (!response.ok) return false;

    const body = await readUnknownJson(response);
    return (
      typeof body === "object" &&
      body !== null &&
      "status" in body &&
      body.status === "UP"
    );
  } catch {
    return false;
  } finally {
    globalThis.clearTimeout(timeout);
  }
}
