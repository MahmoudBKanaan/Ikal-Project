import * as SecureStore from 'expo-secure-store';

const KEY = 'luqma.session.v1';

export interface SessionCredentials {
  accessToken?: string;
  refreshToken?: string;
  tokenType?: 'Local' | 'Bearer';
  expiresAt: number;
  userId: string;
}

export function createCookieSession(userId: string): SessionCredentials {
  return { userId, expiresAt: Date.now() + 8 * 60 * 60 * 1000 };
}

let memorySession: SessionCredentials | null = null;
let sessionSavedHandler: (() => void) | undefined;

export function setSessionSavedHandler(handler: (() => void) | undefined): void {
  sessionSavedHandler = handler;
}

function isSessionCredentials(value: unknown): value is SessionCredentials {
  if (!value || typeof value !== 'object') return false;
  const session = value as Partial<SessionCredentials>;
  return typeof session.userId === 'string'
    && session.userId.trim().length > 0
    && typeof session.expiresAt === 'number'
    && Number.isFinite(session.expiresAt)
    && (session.accessToken === undefined || typeof session.accessToken === 'string')
    && (session.refreshToken === undefined || typeof session.refreshToken === 'string')
    && (session.tokenType === undefined || session.tokenType === 'Local' || session.tokenType === 'Bearer');
}

export async function loadSession(): Promise<SessionCredentials | null> {
  if (memorySession && memorySession.expiresAt > Date.now()) return memorySession;
  if (memorySession) await clearSession();
  const raw = await SecureStore.getItemAsync(KEY);
  if (!raw) return null;
  try {
    const parsed: unknown = JSON.parse(raw);
    if (!isSessionCredentials(parsed) || parsed.expiresAt <= Date.now()) {
      await clearSession();
      return null;
    }
    memorySession = parsed;
    return memorySession;
  }
  catch { await clearSession(); return null; }
}

export async function saveSession(session: SessionCredentials): Promise<void> {
  if (!isSessionCredentials(session) || session.expiresAt <= Date.now()) {
    throw new Error('Cannot persist an invalid or expired session');
  }
  memorySession = session;
  await SecureStore.setItemAsync(KEY, JSON.stringify(session), { keychainAccessible: SecureStore.WHEN_UNLOCKED_THIS_DEVICE_ONLY });
  sessionSavedHandler?.();
}

export async function clearSession(): Promise<void> {
  memorySession = null;
  await SecureStore.deleteItemAsync(KEY);
}

export function peekSession(): SessionCredentials | null { return memorySession; }
