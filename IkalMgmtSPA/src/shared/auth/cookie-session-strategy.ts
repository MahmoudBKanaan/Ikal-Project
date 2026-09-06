import type { SessionTransportStrategy } from "@shared/api/client/session-strategy";

/** Real server-side demo session, protected by the backend's CSRF cookie. */
export const cookieSessionStrategy: SessionTransportStrategy = Object.freeze({
  credentials: "include",
  canRefresh: false,
  authorize: (headers: Headers, method: string) => {
    if (["POST", "PUT", "PATCH", "DELETE"].includes(method)) {
      const value = document.cookie
        .split(";")
        .map((cookie) => cookie.trim())
        .find((cookie) => cookie.startsWith("XSRF-TOKEN="))
        ?.slice(11);
      if (value) headers.set("X-XSRF-TOKEN", decodeURIComponent(value));
    }
    return Promise.resolve();
  },
  refresh: () => Promise.resolve(false),
});
