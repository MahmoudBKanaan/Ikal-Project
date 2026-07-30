export class RateLimitRegistry {
  private readonly blockedUntil = new Map<string, number>();

  block(operationKey: string, until: number): void {
    this.blockedUntil.set(operationKey, until);
  }

  getRetryAt(operationKey: string, now: number): number | null {
    const retryAt = this.blockedUntil.get(operationKey);
    if (retryAt === undefined) return null;
    if (retryAt <= now) {
      this.blockedUntil.delete(operationKey);
      return null;
    }
    return retryAt;
  }
}

export function parseRetryAfter(
  value: string | null,
  now: number,
): number | null {
  if (value === null) return null;
  const seconds = Number(value);
  if (Number.isFinite(seconds) && seconds >= 0) {
    return now + seconds * 1000;
  }
  const timestamp = Date.parse(value);
  return Number.isNaN(timestamp) ? null : Math.max(timestamp, now);
}
