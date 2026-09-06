/** Hosts on which local-development HTTP is intentionally allowed. */
export function isLocalDevelopmentHost(hostname: string): boolean {
  const normalized = hostname
    .trim()
    .toLowerCase()
    .replace(/^\[|\]$/gu, "");

  if (
    normalized === "localhost" ||
    normalized.endsWith(".localhost") ||
    normalized === "::1"
  ) {
    return true;
  }

  const ipv4 = normalized.split(".");
  if (ipv4.length === 4 && ipv4.every((part) => /^\d{1,3}$/u.test(part))) {
    const octets = ipv4.map(Number);
    if (octets.some((octet) => octet < 0 || octet > 255)) return false;
    const first = octets[0] ?? -1;
    const second = octets[1] ?? -1;
    return (
      first === 127 ||
      first === 10 ||
      (first === 172 && second >= 16 && second <= 31) ||
      (first === 192 && second === 168) ||
      (first === 169 && second === 254)
    );
  }

  // IPv6 unique-local (fc00::/7) and link-local (fe80::/10) ranges.
  return (
    /^f[cd][0-9a-f]{2}:/u.test(normalized) ||
    /^fe[89ab][0-9a-f]:/u.test(normalized)
  );
}
