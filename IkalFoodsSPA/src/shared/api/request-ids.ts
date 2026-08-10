const uuidPattern =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu;

export function isUuid(value: unknown): value is string {
  return typeof value === 'string' && uuidPattern.test(value);
}

export function createRequestId(): string {
  return crypto.randomUUID();
}

export function createCorrelationId(): string {
  return crypto.randomUUID();
}

export function readSafeRequestId(...candidates: readonly unknown[]): string | undefined {
  for (const candidate of candidates) {
    if (isUuid(candidate)) return candidate;
  }
  return undefined;
}
