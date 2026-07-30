export type MutationAuthority =
  "server-authoritative" | "optimistic-safe-with-revert";

export function assertOnlineMutation(
  isOnline: boolean,
  authority: MutationAuthority,
): void {
  if (!isOnline) {
    throw new Error(
      authority === "server-authoritative"
        ? "Server-authoritative actions are unavailable offline."
        : "Changes cannot be submitted until the connection is restored.",
    );
  }
}

export async function runOptimisticMutation<TSnapshot, TResult>(
  authority: MutationAuthority,
  snapshot: () => TSnapshot,
  apply: () => void,
  revert: (snapshot: TSnapshot) => void,
  operation: () => Promise<TResult>,
): Promise<TResult> {
  if (authority === "server-authoritative") return operation();
  const previous = snapshot();
  apply();
  try {
    return await operation();
  } catch (error) {
    revert(previous);
    throw error;
  }
}
