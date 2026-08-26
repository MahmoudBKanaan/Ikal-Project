import { HttpTransportError } from "@shared/api/client/transport-state";

export interface ConflictDifference {
  readonly field: string;
  readonly attempted: unknown;
  readonly latest: unknown;
}

export interface OptimisticConflict<
  TDraft extends Readonly<Record<string, unknown>>,
> {
  readonly kind: "optimistic-conflict";
  readonly draft: TDraft;
  readonly latest: TDraft;
  readonly differences: readonly ConflictDifference[];
  readonly status: "review-required";
}

export interface ConflictReapplication<
  TDraft extends Readonly<Record<string, unknown>>,
> {
  readonly kind: "explicit-reapplication";
  readonly draft: TDraft;
  readonly selectedFields: readonly string[];
  readonly status: "ready-for-explicit-submit";
}

export function compareConflictVersions(
  attempted: Readonly<Record<string, unknown>>,
  latest: Readonly<Record<string, unknown>>,
  comparableFields: readonly string[],
): readonly ConflictDifference[] {
  return Object.freeze(
    comparableFields
      .filter((field) => !Object.is(attempted[field], latest[field]))
      .map((field) =>
        Object.freeze({
          field,
          attempted: attempted[field],
          latest: latest[field],
        }),
      ),
  );
}

export function reapplyConflictChanges(
  latest: Readonly<Record<string, unknown>>,
  attempted: Readonly<Record<string, unknown>>,
  explicitlySelectedFields: readonly string[],
): Readonly<Record<string, unknown>> {
  const result = { ...latest };
  for (const field of explicitlySelectedFields)
    result[field] = attempted[field];
  return Object.freeze(result);
}

export function createOptimisticConflict<
  TDraft extends Readonly<Record<string, unknown>>,
>(
  draft: TDraft,
  latest: TDraft,
  comparableFields: readonly (keyof TDraft & string)[],
): OptimisticConflict<TDraft> {
  return Object.freeze({
    kind: "optimistic-conflict",
    draft: Object.freeze({ ...draft }),
    latest: Object.freeze({ ...latest }),
    differences: compareConflictVersions(draft, latest, comparableFields),
    status: "review-required",
  });
}

export function captureOptimisticConflict<
  TDraft extends Readonly<Record<string, unknown>>,
>(
  error: unknown,
  draft: TDraft,
  latest: TDraft,
  comparableFields: readonly (keyof TDraft & string)[],
): OptimisticConflict<TDraft> | null {
  if (
    !(error instanceof HttpTransportError) ||
    error.state.status !== 409 ||
    error.state.kind !== "conflict"
  ) {
    return null;
  }
  return createOptimisticConflict(draft, latest, comparableFields);
}

/**
 * Prepares (but never submits) a new draft after an explicit field choice.
 */
export function prepareConflictReapplication<
  TDraft extends Readonly<Record<string, unknown>>,
>(
  conflict: OptimisticConflict<TDraft>,
  explicitlySelectedFields: readonly (keyof TDraft & string)[],
): ConflictReapplication<TDraft> {
  if (explicitlySelectedFields.length === 0) {
    throw new TypeError(
      "At least one changed field must be explicitly selected",
    );
  }
  const changedFields = new Set(
    conflict.differences.map((difference) => difference.field),
  );
  if (explicitlySelectedFields.some((field) => !changedFields.has(field))) {
    throw new TypeError("Only reviewed conflict fields may be reapplied");
  }
  return Object.freeze({
    kind: "explicit-reapplication",
    draft: reapplyConflictChanges(
      conflict.latest,
      conflict.draft,
      explicitlySelectedFields,
    ) as TDraft,
    selectedFields: Object.freeze([...explicitlySelectedFields]),
    status: "ready-for-explicit-submit",
  });
}
