import { useEffect } from "react";

export function shouldAllowNavigation(
  isDirty: boolean,
  confirmDiscard: () => boolean,
): boolean {
  return !isDirty || confirmDiscard();
}

export function useUnsavedChangesGuard(isDirty: boolean): void {
  useEffect(() => {
    if (!isDirty) return;
    const handleBeforeUnload = (event: BeforeUnloadEvent) => {
      event.preventDefault();
    };
    window.addEventListener("beforeunload", handleBeforeUnload);
    return () => {
      window.removeEventListener("beforeunload", handleBeforeUnload);
    };
  }, [isDirty]);
}
