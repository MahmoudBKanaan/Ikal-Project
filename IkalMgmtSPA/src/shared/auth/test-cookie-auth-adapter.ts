import type { SessionTransportStrategy } from "@shared/api/client/session-strategy";

const csrfProtectedMethods = new Set(["POST", "PATCH", "PUT", "DELETE"]);

function readTestCookie(name: string): string | null {
  const prefix = `${name}=`;
  const value = document.cookie
    .split(";")
    .map((cookie) => cookie.trim())
    .find((cookie) => cookie.startsWith(prefix))
    ?.slice(prefix.length);
  if (!value) return null;
  try {
    return decodeURIComponent(value);
  } catch {
    return null;
  }
}

/** Isolated local/E2E adapter. Never select this in a deployed environment. */
export const testCookieAuthAdapter: SessionTransportStrategy = Object.freeze({
  credentials: "include",
  canRefresh: false,
  authorize: (headers: Headers, method: string) => {
    if (csrfProtectedMethods.has(method)) {
      const token = readTestCookie("XSRF-TOKEN");
      if (token) headers.set("X-XSRF-TOKEN", token);
    }
    return Promise.resolve();
  },
  refresh: () => Promise.resolve(false),
});
