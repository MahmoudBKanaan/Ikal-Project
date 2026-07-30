import type { CurrentScope, GrantedScopeChoice } from "./current-scope";
import { isGrantedScope } from "./current-scope";
import { prepareScopeTransition } from "./scope-transition";

export async function handleScopeRevocation(
  current: CurrentScope,
  grants: readonly GrantedScopeChoice[],
  refreshAccess: () => Promise<void>,
): Promise<boolean> {
  const revoked = Object.entries(current).some(([kind, entry]) =>
    entry === null
      ? false
      : !isGrantedScope(grants, kind as keyof CurrentScope, entry.id),
  );
  if (!revoked) return false;
  await prepareScopeTransition("/");
  await refreshAccess();
  return true;
}
