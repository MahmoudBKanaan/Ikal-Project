export function safeReturnPath(value: string | null | undefined): string {
  if (value?.startsWith("/") !== true) return "/";
  if (value.startsWith("//") || value.includes("\\")) return "/";
  try {
    const parsed = new URL(value, window.location.origin);
    if (parsed.origin !== window.location.origin) return "/";
    if (parsed.pathname === "/auth" || parsed.pathname.startsWith("/auth/"))
      return "/";
    return `${parsed.pathname}${parsed.search}${parsed.hash}`;
  } catch {
    return "/";
  }
}
