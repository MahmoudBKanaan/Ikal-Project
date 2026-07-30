export type RecoveryClassification = "safe" | "secret" | "one-time-token";

export function recoverFormValues<T extends Record<string, unknown>>(
  values: T,
  classifications: { readonly [K in keyof T]: RecoveryClassification },
): Partial<T> {
  const recovered: Partial<T> = {};
  for (const key of Object.keys(classifications) as (keyof T)[]) {
    if (classifications[key] === "safe") recovered[key] = values[key];
  }
  return Object.freeze(recovered);
}
