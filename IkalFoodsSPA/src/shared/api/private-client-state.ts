/**
 * Clears accidental private client state after unexpected 401/403 on anonymous routes.
 * Does not introduce applicant login, profile, or application-status navigation.
 *
 * Extensible registry of keys that product features may register later for CV tokens,
 * form drafts, CAPTCHA tokens, etc. Only known prefixes/keys are touched.
 */

const SESSION_KEY_PREFIXES = ['ikal.public.flow.', 'ikal.public.private.'] as const;

const LOCAL_KEY_PREFIXES = ['ikal.public.flow.', 'ikal.public.private.'] as const;

function clearPrefixedKeys(storage: Storage, prefixes: readonly string[]): void {
  const keysToRemove: string[] = [];
  for (let index = 0; index < storage.length; index += 1) {
    const key = storage.key(index);
    if (key && prefixes.some((prefix) => key.startsWith(prefix))) {
      keysToRemove.push(key);
    }
  }
  for (const key of keysToRemove) {
    storage.removeItem(key);
  }
}

export function clearAccidentalPrivateClientState(): void {
  try {
    if (typeof sessionStorage !== 'undefined') {
      clearPrefixedKeys(sessionStorage, SESSION_KEY_PREFIXES);
    }
  } catch {
    // Storage may be blocked; continue without throwing.
  }

  try {
    if (typeof localStorage !== 'undefined') {
      clearPrefixedKeys(localStorage, LOCAL_KEY_PREFIXES);
    }
  } catch {
    // Storage may be blocked; continue without throwing.
  }
}
