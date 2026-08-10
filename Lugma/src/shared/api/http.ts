import NetInfo from '@react-native-community/netinfo';
import { clearSession, loadSession, saveSession, type SessionCredentials } from '@/shared/auth/session-store';
import { runtime } from '@/shared/config/runtime';
import { getLocale } from '@/shared/i18n';
import { ApiError, mapStatus } from './errors';
import { requiresAuthorization } from './request-policy';

let refreshInFlight: Promise<SessionCredentials | null> | null = null;
let onAuthenticationLost: (() => void) | undefined;
export function setAuthenticationLostHandler(handler: () => void): void { onAuthenticationLost = handler; }

async function refreshSession(refreshToken: string): Promise<SessionCredentials | null> {
  const response = await fetch(`${runtime.apiUrl}/api/v1/auth/session/refresh`, { method: 'POST', headers: { 'Content-Type': 'application/json', 'Accept-Language': getLocale() }, body: JSON.stringify({ refreshToken }) });
  if (!response.ok) return null;
  const next = await response.json() as SessionCredentials;
  await saveSession(next);
  return next;
}

async function authorizedHeaders(headers?: HeadersInit, includeAuthorization = true): Promise<Headers> {
  const result = new Headers(headers);
  result.set('Accept', 'application/json'); result.set('Accept-Language', getLocale());
  if (includeAuthorization) {
    const session = await loadSession();
    if (session?.accessToken) result.set('Authorization', `Bearer ${session.accessToken}`);
  }
  return result;
}

export async function apiRequest<T>(path: string, init: RequestInit = {}, retry401 = true): Promise<T> {
  const network = await NetInfo.fetch(); if (network.isConnected === false) throw new ApiError('OFFLINE', 'No network connection');
  const controller = new AbortController(); const timeout = setTimeout(() => controller.abort(), runtime.requestTimeoutMs);
  try {
    const response = await fetch(`${runtime.apiUrl}${path}`, { ...init, credentials: 'include', headers: await authorizedHeaders(init.headers, requiresAuthorization(path)), signal: controller.signal });
    if (response.status === 401 && retry401) {
      const session = await loadSession();
      if (session?.refreshToken) { refreshInFlight ??= refreshSession(session.refreshToken).finally(() => { refreshInFlight = null; }); if (await refreshInFlight) return apiRequest<T>(path, init, false); }
      await clearSession(); onAuthenticationLost?.(); throw new ApiError('UNAUTHORIZED', 'Authentication required', 401);
    }
    if (!response.ok) throw new ApiError(mapStatus(response.status), 'Request failed', response.status, response.headers.get('x-request-id') ?? undefined, Number(response.headers.get('retry-after')) || undefined);
    if (response.status === 204) return undefined as T;
    return await response.json() as T;
  } catch (error) {
    if (error instanceof ApiError) throw error;
    if (error instanceof Error && error.name === 'AbortError') throw new ApiError('TIMEOUT', 'Request timed out');
    throw new ApiError('UNKNOWN', 'Network request failed');
  } finally { clearTimeout(timeout); }
}

export function jsonBody(value: unknown): Pick<RequestInit, 'body' | 'headers'> { return { body: JSON.stringify(value), headers: { 'Content-Type': 'application/json' } }; }
export function idempotencyHeaders(key = crypto.randomUUID()): HeadersInit { return { 'Idempotency-Key': key }; }
