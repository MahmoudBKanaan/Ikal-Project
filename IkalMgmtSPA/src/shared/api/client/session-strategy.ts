export interface SessionTransportStrategy {
  readonly credentials: RequestCredentials;
  readonly canRefresh: boolean;
  authorize(headers: Headers, method: string): Promise<void>;
  refresh(): Promise<boolean>;
}

const csrfProtectedMethods = new Set(["POST", "PATCH", "PUT", "DELETE"]);

export function readCookie(name: string): string | null {
  if (typeof document === "undefined") return null;
  const prefix = `${name}=`;
  const value = document.cookie
    .split(";")
    .map((cookie) => cookie.trim())
    .find((cookie) => cookie.startsWith(prefix))
    ?.slice(prefix.length);
  if (value === undefined || value.length === 0) return null;
  try {
    return decodeURIComponent(value);
  } catch {
    return null;
  }
}

export const anonymousSessionStrategy: SessionTransportStrategy = Object.freeze(
  {
    credentials: "omit",
    canRefresh: false,
    authorize: async () => Promise.resolve(),
    refresh: async () => Promise.resolve(false),
  },
);

export const cookieSessionStrategy: SessionTransportStrategy = Object.freeze({
  credentials: "include",
  canRefresh: false,
  authorize: (headers: Headers, method: string) => {
    if (!csrfProtectedMethods.has(method)) return Promise.resolve();
    const token = readCookie("XSRF-TOKEN");
    if (token) headers.set("X-XSRF-TOKEN", token);
    return Promise.resolve();
  },
  refresh: async () => Promise.resolve(false),
});
