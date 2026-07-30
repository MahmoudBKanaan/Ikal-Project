export async function confirmDifferentMutationScope(
  currentScopeId: string | null,
  targetScopeId: string,
  confirm: () => boolean | Promise<boolean>,
): Promise<boolean> {
  return currentScopeId === targetScopeId ? true : confirm();
}
