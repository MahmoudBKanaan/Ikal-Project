export interface ConflictDifference {
  readonly field: string;
  readonly attempted: unknown;
  readonly latest: unknown;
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
