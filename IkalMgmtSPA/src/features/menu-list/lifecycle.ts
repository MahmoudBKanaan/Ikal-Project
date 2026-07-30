export function confirmMenuDeactivation(
  impactWarning: string | null,
  confirm: (message: string) => boolean = (message) => window.confirm(message),
): boolean {
  if (impactWarning === null || impactWarning.trim().length === 0) return false;
  return confirm(impactWarning);
}
