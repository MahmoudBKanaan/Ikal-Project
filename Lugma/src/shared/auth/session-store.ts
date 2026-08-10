import * as SecureStore from 'expo-secure-store';

const KEY = 'luqma.session.v1';

export interface SessionCredentials {
  accessToken?: string;
  refreshToken?: string;
  expiresAt: number;
  userId: string;
}

export function createCookieSession(userId: string): SessionCredentials {
  return { userId, expiresAt: Date.now() + 8 * 60 * 60 * 1000 };
}

let memorySession: SessionCredentials | null = null;

export async function loadSession(): Promise<SessionCredentials | null> {
  if (memorySession && memorySession.expiresAt > Date.now()) return memorySession;
  if (memorySession) await clearSession();
  const raw = await SecureStore.getItemAsync(KEY);
  if (!raw) return null;
  try {
    memorySession = JSON.parse(raw) as SessionCredentials;
    if (!memorySession.expiresAt || memorySession.expiresAt <= Date.now()) {
      await clearSession();
      return null;
    }
    return memorySession;
  }
  catch { await clearSession(); return null; }
}

export async function saveSession(session: SessionCredentials): Promise<void> {
  memorySession = session;
  await SecureStore.setItemAsync(KEY, JSON.stringify(session), { keychainAccessible: SecureStore.WHEN_UNLOCKED_THIS_DEVICE_ONLY });
}

export async function clearSession(): Promise<void> {
  memorySession = null;
  await SecureStore.deleteItemAsync(KEY);
}

export function peekSession(): SessionCredentials | null { return memorySession; }
