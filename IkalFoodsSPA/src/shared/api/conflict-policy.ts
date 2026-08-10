/**
 * 409 conflict recovery (L-008): refetch authoritative public data and preserve
 * only allowlisted safe draft fields. Secrets, CAPTCHA tokens, files, and signed
 * upload artifacts are never retained for resubmit without re-selection.
 */

export const DEFAULT_UNSAFE_DRAFT_FIELDS = [
  'captchaToken',
  'captcha',
  'password',
  'completionToken',
  'uploadUrl',
  'signedUrl',
  'cvFile',
  'file',
  'cv',
  'authorization',
  'token',
] as const;

export type ConflictRecoveryPlan<TDraft extends Record<string, unknown>> = Readonly<{
  action: 'refetch-and-preserve-safe-draft';
  requireExplicitResubmit: true;
  preservedDraft: Readonly<Partial<TDraft>>;
  discardedFields: readonly string[];
  preservedFields: readonly string[];
}>;

function isPlainRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

/**
 * Filters a draft to safe fields only. `safeFieldNames` is an allowlist from the
 * form schema; anything not listed is discarded. Unsafe names are always discarded
 * even if listed by mistake.
 */
export function preserveSafeDraftInput<TDraft extends Record<string, unknown>>(
  draft: TDraft,
  safeFieldNames: readonly string[],
  unsafeFieldNames: readonly string[] = DEFAULT_UNSAFE_DRAFT_FIELDS,
): ConflictRecoveryPlan<TDraft> {
  const unsafe = new Set(unsafeFieldNames.map((name) => name.toLowerCase()));
  const allow = new Set(safeFieldNames);
  const preserved: Record<string, unknown> = {};
  const preservedFields: string[] = [];
  const discardedFields: string[] = [];

  for (const [key, value] of Object.entries(draft)) {
    const lower = key.toLowerCase();
    if (unsafe.has(lower) || !allow.has(key)) {
      discardedFields.push(key);
      continue;
    }
    // Nested file-like values are never safe to keep.
    if (typeof File !== 'undefined' && value instanceof File) {
      discardedFields.push(key);
      continue;
    }
    if (typeof Blob !== 'undefined' && value instanceof Blob) {
      discardedFields.push(key);
      continue;
    }
    preserved[key] = value;
    preservedFields.push(key);
  }

  return Object.freeze({
    action: 'refetch-and-preserve-safe-draft',
    requireExplicitResubmit: true,
    preservedDraft: Object.freeze(preserved) as Readonly<Partial<TDraft>>,
    discardedFields: Object.freeze(discardedFields),
    preservedFields: Object.freeze(preservedFields),
  });
}

export type ConflictHandlerResult<TData, TDraft extends Record<string, unknown>> = Readonly<{
  plan: ConflictRecoveryPlan<TDraft>;
  refetched: TData;
}>;

/**
 * Runs the canonical 409 recovery sequence: preserve safe draft → refetch → require resubmit.
 */
export async function handleConflictWithRefetch<TData, TDraft extends Record<string, unknown>>(
  options: Readonly<{
    draft: TDraft;
    safeFieldNames: readonly string[];
    unsafeFieldNames?: readonly string[];
    refetch: () => Promise<TData>;
  }>,
): Promise<ConflictHandlerResult<TData, TDraft>> {
  const plan = preserveSafeDraftInput(
    options.draft,
    options.safeFieldNames,
    options.unsafeFieldNames,
  );
  const refetched = await options.refetch();
  return Object.freeze({ plan, refetched });
}

export function isConflictDraft(value: unknown): value is Record<string, unknown> {
  return isPlainRecord(value);
}
