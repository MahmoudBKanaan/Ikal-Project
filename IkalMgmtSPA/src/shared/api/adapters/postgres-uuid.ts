const canonicalUuidPattern =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu;

/**
 * PostgreSQL and java.util.UUID accept canonical UUID text independently of
 * RFC version and variant bits. Deterministic business identifiers therefore
 * must not be narrowed to UUID versions 1-5 at the client boundary.
 */
export function isCanonicalPostgresUuid(value: string): boolean {
  return canonicalUuidPattern.test(value);
}
