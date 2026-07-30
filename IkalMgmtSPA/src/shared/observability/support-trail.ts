const uuidPattern =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu;

export interface SupportTrailEntry {
  readonly release: string;
  readonly environment: "local" | "dev" | "staging" | "production";
  readonly recordedAt: string;
  readonly requestId: string | null;
  readonly correlationId: string | null;
}

/**
 * Bounded in-memory support diagnostics. This is not a business/security audit
 * record and never replaces or duplicates the backend audit authority.
 */
export class FrontendSupportTrail {
  private readonly entries: SupportTrailEntry[] = [];

  constructor(
    private readonly metadata: Pick<
      SupportTrailEntry,
      "release" | "environment"
    >,
    private readonly maximumEntries = 50,
  ) {}

  record(input: {
    readonly recordedAt: string;
    readonly requestId?: string;
    readonly correlationId?: string;
  }): void {
    const requestId = validateId(input.requestId);
    const correlationId = validateId(input.correlationId);
    if (requestId === null && correlationId === null) return;
    this.entries.push(
      Object.freeze({
        ...this.metadata,
        recordedAt: input.recordedAt,
        requestId,
        correlationId,
      }),
    );
    if (this.entries.length > this.maximumEntries) this.entries.shift();
  }

  snapshot(): readonly SupportTrailEntry[] {
    return Object.freeze([...this.entries]);
  }

  clear(): void {
    this.entries.length = 0;
  }
}

function validateId(value: string | undefined): string | null {
  return value !== undefined && uuidPattern.test(value) ? value : null;
}
