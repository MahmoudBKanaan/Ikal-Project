/**
 * Honors `Retry-After` for public write/read operations (L-010).
 * Local dev tests assert blocking until the server-provided window elapses.
 */

export function parseRetryAfterMs(
  value: string | null | undefined,
  now: number = Date.now(),
): number | null {
  if (value === null || value === undefined || value.trim() === '') return null;

  const asSeconds = Number.parseInt(value, 10);
  if (Number.isFinite(asSeconds) && String(asSeconds) === value.trim() && asSeconds >= 0) {
    return now + asSeconds * 1000;
  }

  // HTTP-date form
  const asDate = Date.parse(value);
  if (Number.isNaN(asDate)) return null;
  return Math.max(asDate, now);
}

export function parseRetryAfterSeconds(
  value: string | null | undefined,
  now: number = Date.now(),
): number | null {
  const until = parseRetryAfterMs(value, now);
  if (until === null) return null;
  return Math.max(0, Math.ceil((until - now) / 1000));
}

export class PublicRateLimitRegistry {
  private readonly blockedUntilMs = new Map<string, number>();

  /** Record a rate-limit window for an operation key. */
  block(operationKey: string, retryAfterSeconds: number | null, now: number = Date.now()): void {
    if (retryAfterSeconds === null || retryAfterSeconds < 0) {
      // Backend omitted Retry-After: apply a conservative local default for UX only.
      this.blockedUntilMs.set(operationKey, now + 30_000);
      return;
    }
    this.blockedUntilMs.set(operationKey, now + retryAfterSeconds * 1000);
  }

  blockUntil(operationKey: string, untilMs: number): void {
    this.blockedUntilMs.set(operationKey, untilMs);
  }

  getRetryAtMs(operationKey: string, now: number = Date.now()): number | null {
    const retryAt = this.blockedUntilMs.get(operationKey);
    if (retryAt === undefined) return null;
    if (retryAt <= now) {
      this.blockedUntilMs.delete(operationKey);
      return null;
    }
    return retryAt;
  }

  remainingSeconds(operationKey: string, now: number = Date.now()): number | null {
    const retryAt = this.getRetryAtMs(operationKey, now);
    if (retryAt === null) return null;
    return Math.max(0, Math.ceil((retryAt - now) / 1000));
  }

  isBlocked(operationKey: string, now: number = Date.now()): boolean {
    return this.getRetryAtMs(operationKey, now) !== null;
  }

  clear(operationKey?: string): void {
    if (operationKey === undefined) {
      this.blockedUntilMs.clear();
      return;
    }
    this.blockedUntilMs.delete(operationKey);
  }
}

/** Process-wide registry used by public write helpers and local integration tests. */
export const publicRateLimitRegistry = new PublicRateLimitRegistry();
